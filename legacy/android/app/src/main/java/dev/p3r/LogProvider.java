package dev.p3r;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;

/** Gives the app a player shares a log to read access to that one log file. */
public final class LogProvider extends ContentProvider {
    static Intent share(Context c, File log) {
        Uri uri = new Uri.Builder().scheme("content").authority(c.getPackageName() + ".logs").appendPath(log.getName()).build();
        File[] shots = Folders.root(c).listFiles(f -> f.isFile() && f.getName().startsWith("ctl-shot-") && f.getName().endsWith(".png"));
        File shot = shots == null ? null : Arrays.stream(shots).max(Comparator.comparingLong(File::lastModified)).orElse(null);
        Intent send;
        android.content.ClipData clip = android.content.ClipData.newRawUri(log.getName(), uri);
        if (shot != null) {
            Uri shotUri = new Uri.Builder().scheme("content").authority(c.getPackageName() + ".logs").appendPath(shot.getName()).build();
            ArrayList<Uri> streams = new ArrayList<>();
            streams.add(uri);
            streams.add(shotUri);
            send = new Intent(Intent.ACTION_SEND_MULTIPLE).setType("*/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            clip.addItem(new android.content.ClipData.Item(shotUri));
        } else {
            send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        send.setClipData(clip);
        return Intent.createChooser(send, shot == null ? "Share log" : "Share log and screenshot");
    }

    private File file(Uri uri) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        File f = null;
        if (name != null && !name.contains("/")) {
            if (name.endsWith(".log")) f = new File(Folders.logs(getContext()), name);
            else if (name.startsWith("ctl-shot-") && name.endsWith(".png")) f = new File(Folders.root(getContext()), name);
        }
        if (f == null || !f.isFile()) throw new FileNotFoundException(String.valueOf(uri));
        return f;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("read only");
        return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
        try {
            File f = file(uri);
            MatrixCursor c = new MatrixCursor(new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
            c.addRow(new Object[] {f.getName(), f.length()});
            return c;
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        String name = uri.getLastPathSegment();
        return name != null && name.startsWith("ctl-shot-") && name.endsWith(".png") ? "image/png" : "text/plain";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] args) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] args) {
        return 0;
    }
}
