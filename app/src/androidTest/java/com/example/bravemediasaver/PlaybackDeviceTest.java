package com.example.bravemediasaver;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayInputStream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
import org.mozilla.geckoview.*;

public final class PlaybackDeviceTest {
    private final Instrumentation ins=InstrumentationRegistry.getInstrumentation();
    interface Work { void run() throws Exception; }
    interface Check { boolean ok() throws Exception; }
    private void ui(Work work) throws Exception {
        AtomicReference<Throwable> failure=new AtomicReference<>();
        ins.runOnMainSync(()->{try{work.run();}catch(Throwable e){failure.set(e);}});
        if(failure.get()!=null)throw new AssertionError(failure.get());
    }
    private void until(String name,Check check) throws Exception {
        long end=SystemClock.uptimeMillis()+45000;
        while(SystemClock.uptimeMillis()<end){if(check.ok())return;Thread.sleep(200);}
        fail("Timed out: "+name);
    }
    private Object field(Object o,String name) throws Exception {
        Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);
    }
    private void command(MainActivity a,String name) throws Exception {
        ui(()->{Method m=MainActivity.class.getDeclaredMethod("webPlayback",String.class);
            m.setAccessible(true);m.invoke(a,name);});
    }
    private String js(WebView web,String code) throws Exception {
        CountDownLatch done=new CountDownLatch(1);AtomicReference<String> value=new AtomicReference<>();
        ui(()->web.evaluateJavascript(code,v->{value.set(v);done.countDown();}));
        assertTrue("JavaScript result",done.await(10,TimeUnit.SECONDS));return value.get();
    }
    private String video() throws Exception {
        String data=new String(ins.getContext().getAssets().open("fixture.b64").readAllBytes(),StandardCharsets.US_ASCII);
        return "<video id='v' playsinline preload='auto' style='width:260px;height:180px' src='data:video/mp4;base64,"+data+"'></video>";
    }
    private MainActivity startMain() {
        Intent i=new Intent(ins.getTargetContext(),MainActivity.class).setAction(Intent.ACTION_SEND)
            .putExtra(Intent.EXTRA_TEXT,"https://example.com")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return (MainActivity)ins.startActivitySync(i);
    }
    private void load(WebView w,String body,String path) throws Exception {
        String html="<!doctype html><meta name='viewport' content='width=device-width'>"+body;
        ui(()->{
            w.stopLoading();
            WebViewClient existing=w.getWebViewClient();
            FixtureClient client=existing instanceof FixtureClient?(FixtureClient)existing:new FixtureClient(existing);
            w.setWebViewClient(client);
            String url="https://fixture.example/"+path;
            client.pages.put(url,html);
            w.loadUrl(url);
        });
    }
    /** Test-only HTTPS responses support real reloads while preserving production page callbacks. */
    private static final class FixtureClient extends WebViewClient {
        final WebViewClient original;
        final ConcurrentHashMap<String,String> pages=new ConcurrentHashMap<>();
        FixtureClient(WebViewClient original){this.original=original;}
        @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
            String html=pages.get(r.getUrl().toString());
            return html==null?original.shouldInterceptRequest(w,r):new WebResourceResponse("text/html","UTF-8",
                new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)));
        }
        @Override public void onPageStarted(WebView w,String u,android.graphics.Bitmap icon){original.onPageStarted(w,u,icon);}
        @Override public void onPageFinished(WebView w,String u){original.onPageFinished(w,u);}
        @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return original.shouldOverrideUrlLoading(w,r);}
    }
    private String hint(MainActivity a) throws Exception {
        AtomicReference<String> r=new AtomicReference<>();
        ui(()->r.set(((TextView)field(a,"playbackHint")).getText().toString()));return r.get();
    }
    private void moving(MainActivity a,WebView w,String expression) throws Exception {
        try { until("video time advances",()->"true".equals(js(w,expression))); }
        catch(AssertionError e) {
            fail("Playback did not advance: "+js(w,PlaybackScripts.inspect())+"; UI="+hint(a));
        }
    }
    @Test public void webViewNativePlayAdvancesAndPauseStops() throws Exception {
        MainActivity a=startMain();
        try{
            WebView w=(WebView)field(a,"web");
            load(w,video(),"main");
            until("video metadata",()->"true".equals(js(w,"!!document.getElementById('v') && v.readyState>=2")));
            assertEquals("Site controls must not be forced on","false",js(w,"v.controls"));
            command(a,"play");
            moving(a,w,"v.currentTime>1 && !v.paused");
            until("honest playback status",()->hint(a).contains("영상 시간 진행 확인"));
            command(a,"pause");
            assertEquals("true",js(w,"v.paused"));
            double before=Double.parseDouble(js(w,"v.currentTime"));Thread.sleep(700);
            assertTrue(Math.abs(Double.parseDouble(js(w,"v.currentTime"))-before)<0.2);
            load(w,video().replace("playsinline","playsinline autoplay"),"next");
            until("next document",()->"true".equals(js(w,"location.pathname==='/next' && !!document.getElementById('v') && v.readyState>=2")));
            ui(()->assertTrue("Autoplay exception must not leak to next page",w.getSettings().getMediaPlaybackRequiresUserGesture()));
            Thread.sleep(700);
            assertEquals("Next page audible autoplay must remain blocked","true",js(w,"v.paused"));
            System.out.println("PASS playback: H264/AAC time progression, pause, controls preserved, gesture policy restored");
        }finally{ui(a::finish);}
    }
    @Test public void sameOriginIframeAndBrokenMediaAreHandled() throws Exception {
        MainActivity a=startMain();
        try{
            WebView w=(WebView)field(a,"web");
            String embedded=video();
            load(w,"<iframe id='frame' style='width:300px;height:220px'></iframe><script>var d=frame.contentDocument;d.open();d.write("+
                JSONObject.quote(embedded)+");d.close();</script>","iframe");
            until("iframe metadata",()->"true".equals(js(w,"!!document.getElementById('frame') && !!frame.contentDocument.getElementById('v') && frame.contentDocument.getElementById('v').readyState>=2")));
            command(a,"play");
            moving(a,w,"frame.contentDocument.getElementById('v').currentTime>1");
            load(w,"<video id='v' style='width:260px;height:180px' src='data:video/mp4;base64,AA=='></video>","broken");
            until("broken element",()->"true".equals(js(w,"!!document.getElementById('v')")));
            command(a,"play");
            until("error is surfaced",()->hint(a).contains("재생 오류"));
            assertFalse(hint(a).contains("영상 시간 진행 확인"));
            System.out.println("PASS playback: same-origin iframe playback and broken source reports failure");
        }finally{ui(a::finish);}
    }
    @Test public void geckoUserTapDecodesVideo() throws Exception {
        Intent i=new Intent(ins.getTargetContext(),CompatibilityActivity.class)
            .putExtra(CompatibilityActivity.EXTRA_URL,"https://example.com")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        CompatibilityActivity a=(CompatibilityActivity)ins.startActivitySync(i);
        try{
            GeckoSession session=(GeckoSession)field(a,"session");
            GeckoView view=(GeckoView)field(a,"view");
            AtomicReference<String> title=new AtomicReference<>("");
            String html="<!doctype html><meta name='viewport' content='width=device-width'>"+video()+
                "<button id='start' style='position:fixed;inset:0;width:100%;height:100%;font-size:30px'>Play test</button>"+
                "<script>v.onloadedmetadata=()=>requestAnimationFrame(()=>requestAnimationFrame(()=>document.title='READY'));"+
                "start.onclick=()=>{start.remove();v.play().catch(e=>document.title='FAIL:'+e.name);};"+
                "v.onplay=()=>document.title='PLAYING';v.ontimeupdate=()=>{if(v.currentTime>1)document.title='PLAYBACK_OK';};"+
                "v.onerror=()=>document.title='MEDIA_ERROR';</script>";
            ui(()->{
                session.stop();
                GeckoSession.NavigationDelegate original=session.getNavigationDelegate();
                // Only this instrumented fixture may use a data document. Production remains HTTPS-only.
                session.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
                    @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,LoadRequest r){
                        return r.uri.startsWith("data:")?GeckoResult.fromValue(AllowOrDeny.ALLOW):original.onLoadRequest(s,r);
                    }
                });
                GeckoSession.ContentDelegate originalContent=session.getContentDelegate();
                session.setContentDelegate(new GeckoSession.ContentDelegate(){
                    @Override public void onTitleChange(GeckoSession s,String t){title.set(t);}
                    @Override public void onCrash(GeckoSession s){originalContent.onCrash(s);}
                });
                session.load(new GeckoSession.Loader().data(html,"text/html"));
            });
            until("Gecko metadata: "+title.get(),()->title.get().equals("READY"));
            int[] loc=new int[2];int[] size=new int[2];
            ui(()->{view.getLocationOnScreen(loc);size[0]=view.getWidth();size[1]=view.getHeight();});
            ui(view::requestFocus);
            ins.waitForIdleSync();
            for(int tap=0;tap<3&&title.get().equals("READY");tap++){
                long now=SystemClock.uptimeMillis();
                MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,loc[0]+size[0]/2f,loc[1]+size[1]/2f,0);
                MotionEvent up=MotionEvent.obtain(now,now+80,MotionEvent.ACTION_UP,loc[0]+size[0]/2f,loc[1]+size[1]/2f,0);
                ins.sendPointerSync(down);ins.sendPointerSync(up);down.recycle();up.recycle();
                Thread.sleep(800);
            }
            try{until("Gecko decoded video time",()->title.get().equals("PLAYBACK_OK"));}
            catch(AssertionError e){fail("Gecko playback state: "+title.get());}
            System.out.println("PASS playback: Gecko user tap decodes H264/AAC and currentTime advances");
        }finally{ui(a::finish);}
    }
}
