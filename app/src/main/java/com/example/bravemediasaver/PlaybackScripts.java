package com.example.bravemediasaver;

/** Page-local, same-origin-only media controls. No native JS bridge or URL collection. */
public final class PlaybackScripts {
    private PlaybackScripts() {}
    private static final String FIND = """
        var videos=[], inaccessible=0, frames=0;
        function collect(w,depth){
          if(depth>6 || frames++>32)return;
          try{
            var d=w.document;
            d.querySelectorAll('video').forEach(function(v){
              var r=v.getBoundingClientRect(),s=w.getComputedStyle(v);
              if(r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden')
                videos.push({v:v,area:r.width*r.height});
            });
            for(var i=0;i<w.frames.length;i++)collect(w.frames[i],depth+1);
          }catch(e){inaccessible++;}
        }
        collect(window,0);
        videos.sort(function(a,b){return b.area-a.area;});
        """;
    public static String command(String command) {
        String operation;
        if ("play".equals(command)) operation = """
            var run={v:v,start:Number(v.currentTime)||0,rejection:''};
            window.__msPlaybackAttempt=run;
            try{
              var p=v.play();
              if(p&&p.catch)p.catch(function(e){
                run.rejection=['NotAllowedError','NotSupportedError','AbortError'].indexOf(e.name)>=0?e.name:'PlaybackError';
              });
            }catch(e){run.rejection='PlaybackError';}
            """;
        else if ("pause".equals(command)) operation="v.pause();";
        else operation="v.pause();try{v.currentTime=0;}catch(e){}";
        return "(function(){"+FIND+"if(!videos.length)return 0;var v=videos[0].v;"+
                operation+"return 1;})()";
    }
    public static String inspect() {
        return "(function(){"+FIND+"""
            var a=window.__msPlaybackAttempt,v=a&&a.v&&a.v.isConnected?a.v:(videos.length?videos[0].v:null);
            return JSON.stringify({count:videos.length,frames:inaccessible,
              playing:!!(v&&!v.paused&&!v.ended),
              advanced:!!(a&&v===a.v&&Number(v.currentTime)>a.start+0.25),
              ready:v?v.readyState:0,network:v?v.networkState:0,
              error:v&&v.error?v.error.code:0,rejection:a?a.rejection:''});
            })()
            """;
    }
}
