package simdashboard.simdash.source;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinNT;

import java.util.Optional;

public class SharedMemoryReader implements AutoCloseable {

    private static final int FILE_MAP_READ = 0x0004;

    private final WinNT.HANDLE handle;
    private final Pointer view;

    private SharedMemoryReader(WinNT.HANDLE handle, Pointer view) {
        this.handle = handle;
        this.view = view;
    }

    public static Optional<SharedMemoryReader> open(String name) {
        return open(name, 0);
    }

    public static Optional<SharedMemoryReader> open(String name, int bytes) {
        if (!System.getProperty("os.name").toLowerCase().contains("win")) {
            return Optional.empty();
        }

        WinNT.HANDLE handle = Kernel32.INSTANCE.OpenFileMapping(FILE_MAP_READ, false, name);
        if (handle == null) {
            return Optional.empty();
        }

        Pointer view = Kernel32.INSTANCE.MapViewOfFile(handle, FILE_MAP_READ, 0, 0, bytes);
        if (view == null) {
            Kernel32.INSTANCE.CloseHandle(handle);
            return Optional.empty();
        }

        return Optional.of(new SharedMemoryReader(handle, view));
    }

    public int readInt(int offset) {
        return view.getInt(offset);
    }

    public float readFloat(int offset) {
        return view.getFloat(offset);
    }

    public Integer readSpeedKmh(int offset) {
        float speed = view.getFloat(offset);
        if (!Float.isFinite(speed) || speed < 0 || speed > 600) {
            return null;
        }
        return Math.round(speed);
    }

    public byte readByte(int offset) {
        return view.getByte(offset);
    }

    @Override
    public void close() {
        Kernel32.INSTANCE.UnmapViewOfFile(view);
        Kernel32.INSTANCE.CloseHandle(handle);
    }
}
