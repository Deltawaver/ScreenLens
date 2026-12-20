package com.ray.screenlens;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.FileNotFoundException;
import java.util.UUID;

public final class CaptureProvider extends ContentProvider {
    private static byte[] imageмяу;
    private static String idмяу;
    private static long expiresмяу;
    static synchronized Uri publish(byte[] bytesмяу) {
        imageмяу = bytesмяу;
        idмяу = UUID.randomUUID().toString();
        expiresмяу = System.currentTimeMillis() + 5 * 60 * 1000L;
        return Uri.parse("content://com.ray.screenlens.capture/" + idмяу + "/screen.jpg");
    }
    private static synchronized byte[] lookup(Uri uriмяу) throws FileNotFoundException {
        if (System.currentTimeMillis() > expiresмяу || imageмяу == null || uriмяу.getPathSegments().size() != 2 ||
                !uriмяу.getPathSegments().get(0).equals(idмяу)) throw new FileNotFoundException("Снимок недоступен или устарел");
        return imageмяу;
    }
    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri uriмяу) { return "image/jpeg"; }
    @Override public Cursor query(Uri uriмяу, String[] projectionмяу, String selectionмяу, String[] argsмяу, String orderмяу) {
        String[] columnsмяу = projectionмяу == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : projectionмяу;
        MatrixCursor cursorмяу = new MatrixCursor(columnsмяу);
        try {
            byte[] bytesмяу = lookup(uriмяу);
            Object[] rowмяу = new Object[columnsмяу.length];
            for (int iмяу=0; iмяу<columnsмяу.length; iмяу++) {
                if (OpenableColumns.DISPLAY_NAME.equals(columnsмяу[iмяу])) rowмяу[iмяу]="screen.jpg";
                if (OpenableColumns.SIZE.equals(columnsмяу[iмяу])) rowмяу[iмяу]=bytesмяу.length;
            }
            cursorмяу.addRow(rowмяу);
        } catch (FileNotFoundException ignoredмяу) {}
        return cursorмяу;
    }
    @Override public ParcelFileDescriptor openFile(Uri uriмяу, String modeмяу) throws FileNotFoundException {
        if (!"r".equals(modeмяу)) throw new FileNotFoundException("read only");
        byte[] bytesмяу = lookup(uriмяу);
        try {
            ParcelFileDescriptor[] pipeмяу = ParcelFileDescriptor.createPipe();
            new Thread(() -> {
                try (ParcelFileDescriptor.AutoCloseOutputStream outputмяу = new ParcelFileDescriptor.AutoCloseOutputStream(pipeмяу[1])) { outputмяу.write(bytesмяу); }
                catch (Exception ignoredмяу) {}
            }, "share-image").start();
            return pipeмяу[0];
        } catch (Exception errorмяу) { throw new FileNotFoundException("Не удалось передать снимок"); }
    }
    @Override public Uri insert(Uri uriмяу, ContentValues valuesмяу) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uriмяу, String selectionмяу, String[] argsмяу) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uriмяу, ContentValues valuesмяу, String selectionмяу, String[] argsмяу) { throw new UnsupportedOperationException(); }
}
