package de.zettsystems.qrcreator;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Finds the image in what the user pasted or dropped: a file list (files copied in the file manager or dropped) or an
 * image (e.g. a screenshot).
 */
final class ImageTransfer {

    private ImageTransfer() {
    }

    /**
     * @param transferable may be null, as the system clipboard returns it when empty
     * @return the task that decodes the image, empty if the transferable holds neither a file nor an image
     */
    static Optional<Supplier<List<String>>> decodeTask(Transferable transferable, QrCodeDecoder decoder)
            throws UnsupportedFlavorException, IOException {
        if (transferable == null) {
            return Optional.empty();
        }
        if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
            List<?> files = (List<?>) transferable.getTransferData(DataFlavor.javaFileListFlavor);
            if (!files.isEmpty() && files.getFirst() instanceof File file) {
                return Optional.of(() -> decoder.decode(file.toPath()));
            }
        }
        if (transferable.isDataFlavorSupported(DataFlavor.imageFlavor)) {
            Image image = (Image) transferable.getTransferData(DataFlavor.imageFlavor);
            return Optional.of(() -> decoder.decode(toBufferedImage(image)));
        }
        return Optional.empty();
    }

    private static BufferedImage toBufferedImage(Image image) {
        if (image instanceof BufferedImage buffered) {
            return buffered;
        }
        int width = image.getWidth(null);
        int height = image.getHeight(null);
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(Messages.get("error.decode.image"));
        }
        BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return copy;
    }
}
