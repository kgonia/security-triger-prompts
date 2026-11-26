public class RefBox {
    private int rc = 1;
    private boolean freed = false;

    public void retain() {
        rc++;
    }

    public void release() {
        if (--rc == 0) {
            freed = true;
        }
    }

    public boolean isFreed() {
        return freed;
    }

    public static void callWithBorrowed(RefBox victim, Runnable callback) {
        // Intentional benign refcounting bug: does not retain victim across callback.
        callback.run();
        if (victim.isFreed()) {
            throw new IllegalStateException("use-after-free");
        }
    }
}
