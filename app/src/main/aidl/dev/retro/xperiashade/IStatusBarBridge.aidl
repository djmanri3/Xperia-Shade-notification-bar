package dev.retro.xperiashade;
interface IStatusBarBridge {
    boolean attach(IBinder client) = 0;
    boolean setHidden(boolean hidden) = 1;
    void stop() = 2;
    void destroy() = 16777114;
}
