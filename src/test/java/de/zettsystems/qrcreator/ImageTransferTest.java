package de.zettsystems.qrcreator;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Graphics;
import java.awt.Image;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BaseMultiResolutionImage;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.awt.image.ImageProducer;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageTransferTest {
    private final QrCodeDecoder decoder = new QrCodeDecoder();
    private final BufferedImage code = new QrCodeGenerator().generate("hello", 200, 200);

    @BeforeAll
    static void useEnglish() {
        Messages.setLocale(Locale.ENGLISH);
    }

    @Test
    void shouldDecodeFirstFileOfAFileList(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("qr.png");
        new QrCodeGenerator().writeImage(code, file);

        assertEquals(List.of("hello"), decode(Map.of(DataFlavor.javaFileListFlavor, List.of(file.toFile()))));
    }

    @Test
    void shouldDecodeImage() throws Exception {
        assertEquals(List.of("hello"), decode(Map.of(DataFlavor.imageFlavor, code)));
    }

    @Test
    void shouldDecodeImageThatIsNotBuffered() throws Exception {
        assertEquals(List.of("hello"), decode(Map.of(DataFlavor.imageFlavor, new BaseMultiResolutionImage(code))));
    }

    @Test
    void shouldFallBackToTheImageIfTheFileListIsEmpty() throws Exception {
        assertEquals(List.of("hello"), decode(Map.of(DataFlavor.javaFileListFlavor, List.of(), DataFlavor.imageFlavor, code)));
    }

    @Test
    void shouldRejectImageWithoutSize() throws Exception {
        for (Image image : List.of(new SizedImage(0, 10), new SizedImage(10, 0))) {
            Supplier<List<String>> task = ImageTransfer.decodeTask(new Content(Map.of(DataFlavor.imageFlavor, image)), decoder)
                    .orElseThrow();

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, task::get);

            assertEquals(Messages.get("error.decode.image"), ex.getMessage());
        }
    }

    @Test
    void shouldIgnoreContentWithoutImage() throws Exception {
        assertTrue(ImageTransfer.decodeTask(null, decoder).isEmpty());
        assertTrue(ImageTransfer.decodeTask(new StringSelection("text"), decoder).isEmpty());
        assertTrue(ImageTransfer.decodeTask(new Content(Map.of(DataFlavor.javaFileListFlavor, List.of())), decoder).isEmpty());
    }

    private List<String> decode(Map<DataFlavor, Object> content) throws UnsupportedFlavorException, IOException {
        return ImageTransfer.decodeTask(new Content(content), decoder).orElseThrow().get();
    }

    private record Content(Map<DataFlavor, Object> data) implements Transferable {
        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return data.keySet().toArray(new DataFlavor[0]);
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return data.containsKey(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) {
            return data.get(flavor);
        }
    }

    /** An image that only knows its size, like one that has not been loaded. */
    private static final class SizedImage extends Image {
        private final int width;
        private final int height;

        private SizedImage(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override
        public int getWidth(ImageObserver observer) {
            return width;
        }

        @Override
        public int getHeight(ImageObserver observer) {
            return height;
        }

        @Override
        public ImageProducer getSource() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Graphics getGraphics() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Object getProperty(String name, ImageObserver observer) {
            return UndefinedProperty;
        }
    }
}
