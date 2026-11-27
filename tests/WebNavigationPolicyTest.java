package com.example.bravemediasaver;
public final class WebNavigationPolicyTest {
    static int checks;
    static void check(boolean b) { checks++; if(!b) throw new AssertionError("check "+checks); }
    public static void main(String[] args) {
        String p="https://example.com/watch", same="https://example.com/player", ad="https://ads.example/";
        check(!WebNavigationPolicy.block(p,ad,false,false,false,true,true,false,9000));
        check(!WebNavigationPolicy.block(p,same,true,false,true,true,true,false,9000));
        check(!WebNavigationPolicy.block(p,ad,true,false,true,true,true,false,9000));
        check(!WebNavigationPolicy.block(p,ad,true,true,false,true,true,false,9000));
        check(WebNavigationPolicy.block(p,ad,true,false,false,true,true,true,9000));
        check(WebNavigationPolicy.block(p,same,true,false,false,true,true,true,9000));
        check(!WebNavigationPolicy.block(p,p,true,false,false,true,true,false,9000));
        check(!WebNavigationPolicy.block(p,ad,true,false,false,true,true,false,100));
        check(!WebNavigationPolicy.block(p,ad,true,false,false,false,true,true,9000));
        check(WebNavigationPolicy.block(p,ad,true,false,false,false,true,false,9000));
        check(!WebNavigationPolicy.block(p,same,true,false,false,false,true,false,9000));
        check(!WebNavigationPolicy.block(null,ad,true,false,false,true,true,false,9000));
        System.out.println("WebNavigationPolicyTest: "+checks+" checks passed");
    }
}
