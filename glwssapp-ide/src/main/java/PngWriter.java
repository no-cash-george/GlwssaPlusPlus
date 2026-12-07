import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

public final class PngWriter {

    private static final byte[] PNG_SIGNATURE = {
            (byte) 137, 80, 78, 71, 13, 10, 26, 10
    };

    private PngWriter() {}

    public static void write(WritableImage image, File destination) throws IOException {
        int width = (int) Math.round(image.getWidth());
        int height = (int) Math.round(image.getHeight());
        PixelReader reader = image.getPixelReader();

        // Build filtered scanlines (filter type 0 = None, followed by RGBA bytes)
        ByteArrayOutputStream rawScanlines = new ByteArrayOutputStream(height * (1 + width * 4));
        for (int y = 0; y < height; y++) {
            rawScanlines.write(0);
            for (int x = 0; x < width; x++) {
                int argb = reader.getArgb(x, y);
                rawScanlines.write((argb >> 16) & 0xFF); // R
                rawScanlines.write((argb >> 8) & 0xFF);  // G
                rawScanlines.write(argb & 0xFF);         // B
                rawScanlines.write((argb >> 24) & 0xFF); // A
            }
        }

        ByteArrayOutputStream compressedData = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(compressedData)) {
            deflater.write(rawScanlines.toByteArray());
        }

        ByteBuffer ihdr = ByteBuffer.allocate(13);
        ihdr.putInt(width);
        ihdr.putInt(height);
        ihdr.put((byte) 8); // Bit depth
        ihdr.put((byte) 6); // Color type: RGBA
        ihdr.put((byte) 0); // Compression method
        ihdr.put((byte) 0); // Filter method
        ihdr.put((byte) 0); // Interlace method

        try (FileOutputStream out = new FileOutputStream(destination)) {
            out.write(PNG_SIGNATURE);
            writeChunk(out, "IHDR", ihdr.array());
            writeChunk(out, "IDAT", compressedData.toByteArray());
            writeChunk(out, "IEND", new byte[0]);
        }
    }

    private static void writeChunk(FileOutputStream out, String type, byte[] data) throws IOException {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);

        ByteBuffer lengthBuf = ByteBuffer.allocate(4);
        lengthBuf.putInt(data.length);
        out.write(lengthBuf.array());
        out.write(typeBytes);
        out.write(data);

        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);

        ByteBuffer crcBuf = ByteBuffer.allocate(4);
        crcBuf.putInt((int) crc.getValue());
        out.write(crcBuf.array());
    }
}