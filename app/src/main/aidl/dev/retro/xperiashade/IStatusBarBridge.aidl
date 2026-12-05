package dev.retro.xperiashade;
interface IStatusBarBridge {
    boolean attach(IBinder client);
    boolean setHidden(boolean hidden);
    void stop();
}
