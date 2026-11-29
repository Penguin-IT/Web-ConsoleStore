package com.example.consolestore.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class ProductImageStorage {

    public static final String URL_PREFIX = "/images/products/uploads/";
    private static final Logger log = LoggerFactory.getLogger(ProductImageStorage.class);
    private final Path directory;

    public ProductImageStorage(
            @Value("${store.product-images.directory:./uploads/products}") String directory
    ) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public Path directory() {
        return directory;
    }

    public String save(MultipartFile file) {
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new IllegalArgumentException("Ảnh tối đa 5 MB.");
        }

        BufferedImage image;
        try (var raw = file.getInputStream();
             var input = new MemoryCacheImageInputStream(raw)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException("Tệp ảnh phải là JPG hoặc PNG.");
            }

            var reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!"JPEG".equalsIgnoreCase(format) && !"PNG".equalsIgnoreCase(format)) {
                    throw new IllegalArgumentException("Tệp ảnh phải là JPG hoặc PNG.");
                }

                reader.setInput(input, true, true);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 8_000_000L) {
                    throw new IllegalArgumentException("Ảnh tối đa 8 triệu điểm ảnh.");
                }

                image = reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Không đọc được tệp ảnh.", exception);
        }

        String name = UUID.randomUUID().toString().replace("-", "") + ".png";
        Path destination = directory.resolve(name);
        Path temp = null;

        try {
            Files.createDirectories(directory);
            temp = Files.createTempFile(directory, "image-", ".tmp");

            if (!ImageIO.write(image, "png", temp.toFile())) {
                throw new IOException("PNG writer unavailable");
            }

            Files.move(temp, destination);
        } catch (IOException exception) {
            log.warn("Cannot store product image", exception);
            throw new IllegalArgumentException("Không lưu được ảnh sản phẩm.");
        } finally {
            if (temp != null) delete(temp);
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) delete(destination);
                    }
                }
        );

        return URL_PREFIX + name;
    }

    private void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            log.warn("Cannot remove product image {}", file.getFileName(), exception);
        }
    }
}