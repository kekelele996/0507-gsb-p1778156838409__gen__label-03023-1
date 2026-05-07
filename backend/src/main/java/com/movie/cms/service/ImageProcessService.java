package com.movie.cms.service;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import com.drew.metadata.exif.GpsDirectory;
import net.coobird.thumbnailator.Thumbnails;
import net.coobird.thumbnailator.geometry.Positions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.HashMap;
import java.util.Map;

@Service
public class ImageProcessService {

    @Value("${image.watermark.enabled:true}")
    private boolean watermarkEnabled;

    @Value("${image.watermark.text:© MovieCMS}")
    private String watermarkText;

    @Value("${image.watermark.opacity:0.5}")
    private float watermarkOpacity;

    @Value("${image.strip-exif:true}")
    private boolean stripExif;

    /**
     * 生成多尺寸缩略图
     */
    public Map<String, byte[]> generateThumbnails(InputStream inputStream, String format) throws IOException {
        BufferedImage original = ImageIO.read(inputStream);
        Map<String, byte[]> thumbnails = new HashMap<>();

        // 小图 150x200
        thumbnails.put("small", resize(original, 150, 200, format));
        // 中图 300x400
        thumbnails.put("medium", resize(original, 300, 400, format));
        // 大图 600x800
        thumbnails.put("large", resize(original, 600, 800, format));

        return thumbnails;
    }

    /**
     * 调整图片尺寸
     */
    public byte[] resize(BufferedImage image, int width, int height, String format) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Thumbnails.of(image)
                .size(width, height)
                .keepAspectRatio(true)
                .outputFormat(format)
                .toOutputStream(baos);
        return baos.toByteArray();
    }

    /**
     * 添加水印
     */
    public byte[] addWatermark(InputStream inputStream, String format) throws IOException {
        if (!watermarkEnabled) {
            return inputStream.readAllBytes();
        }

        BufferedImage original = ImageIO.read(inputStream);
        BufferedImage watermarked = new BufferedImage(
                original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_RGB);

        Graphics2D g2d = watermarked.createGraphics();
        g2d.drawImage(original, 0, 0, null);

        // 设置水印样式
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, watermarkOpacity));
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 30));

        FontMetrics fm = g2d.getFontMetrics();
        int x = original.getWidth() - fm.stringWidth(watermarkText) - 20;
        int y = original.getHeight() - 20;

        g2d.drawString(watermarkText, x, y);
        g2d.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(watermarked, format, baos);
        return baos.toByteArray();
    }

    /**
     * 压缩图片
     */
    public byte[] compress(InputStream inputStream, float quality, String format) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Thumbnails.of(inputStream)
                .scale(1.0)
                .outputQuality(quality)
                .outputFormat(format)
                .toOutputStream(baos);
        return baos.toByteArray();
    }

    /**
     * 获取图片尺寸
     */
    public int[] getImageDimensions(InputStream inputStream) throws IOException {
        BufferedImage image = ImageIO.read(inputStream);
        return new int[]{image.getWidth(), image.getHeight()};
    }

    /**
     * 裁剪为指定比例
     */
    public byte[] cropToRatio(InputStream inputStream, double ratio, String format) throws IOException {
        BufferedImage original = ImageIO.read(inputStream);
        int width = original.getWidth();
        int height = original.getHeight();

        int newWidth, newHeight;
        if ((double) width / height > ratio) {
            newHeight = height;
            newWidth = (int) (height * ratio);
        } else {
            newWidth = width;
            newHeight = (int) (width / ratio);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Thumbnails.of(original)
                .sourceRegion(Positions.CENTER, newWidth, newHeight)
                .size(newWidth, newHeight)
                .outputFormat(format)
                .toOutputStream(baos);
        return baos.toByteArray();
    }

    /**
     * 提取EXIF信息
     */
    public Map<String, Object> extractExifInfo(InputStream inputStream) {
        Map<String, Object> exifInfo = new HashMap<>();
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(inputStream);

            // 基本EXIF信息
            ExifIFD0Directory ifd0Dir = metadata.getFirstDirectoryOfType(ExifIFD0Directory.class);
            if (ifd0Dir != null) {
                if (ifd0Dir.containsTag(ExifIFD0Directory.TAG_MAKE)) {
                    exifInfo.put("cameraMake", ifd0Dir.getString(ExifIFD0Directory.TAG_MAKE));
                }
                if (ifd0Dir.containsTag(ExifIFD0Directory.TAG_MODEL)) {
                    exifInfo.put("cameraModel", ifd0Dir.getString(ExifIFD0Directory.TAG_MODEL));
                }
                if (ifd0Dir.containsTag(ExifIFD0Directory.TAG_ORIENTATION)) {
                    exifInfo.put("orientation", ifd0Dir.getInt(ExifIFD0Directory.TAG_ORIENTATION));
                }
                if (ifd0Dir.containsTag(ExifIFD0Directory.TAG_SOFTWARE)) {
                    exifInfo.put("software", ifd0Dir.getString(ExifIFD0Directory.TAG_SOFTWARE));
                }
            }

            // 详细EXIF信息
            ExifSubIFDDirectory subIfdDir = metadata.getFirstDirectoryOfType(ExifSubIFDDirectory.class);
            if (subIfdDir != null) {
                if (subIfdDir.containsTag(ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL)) {
                    exifInfo.put("dateTimeOriginal", subIfdDir.getString(ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL));
                }
                if (subIfdDir.containsTag(ExifSubIFDDirectory.TAG_EXPOSURE_TIME)) {
                    exifInfo.put("exposureTime", subIfdDir.getString(ExifSubIFDDirectory.TAG_EXPOSURE_TIME));
                }
                if (subIfdDir.containsTag(ExifSubIFDDirectory.TAG_FNUMBER)) {
                    exifInfo.put("fNumber", subIfdDir.getString(ExifSubIFDDirectory.TAG_FNUMBER));
                }
                if (subIfdDir.containsTag(ExifSubIFDDirectory.TAG_ISO_EQUIVALENT)) {
                    exifInfo.put("iso", subIfdDir.getInt(ExifSubIFDDirectory.TAG_ISO_EQUIVALENT));
                }
                if (subIfdDir.containsTag(ExifSubIFDDirectory.TAG_FOCAL_LENGTH)) {
                    exifInfo.put("focalLength", subIfdDir.getString(ExifSubIFDDirectory.TAG_FOCAL_LENGTH));
                }
                if (subIfdDir.containsTag(ExifSubIFDDirectory.TAG_EXIF_IMAGE_WIDTH)) {
                    exifInfo.put("imageWidth", subIfdDir.getInt(ExifSubIFDDirectory.TAG_EXIF_IMAGE_WIDTH));
                }
                if (subIfdDir.containsTag(ExifSubIFDDirectory.TAG_EXIF_IMAGE_HEIGHT)) {
                    exifInfo.put("imageHeight", subIfdDir.getInt(ExifSubIFDDirectory.TAG_EXIF_IMAGE_HEIGHT));
                }
            }

            // GPS信息
            GpsDirectory gpsDir = metadata.getFirstDirectoryOfType(GpsDirectory.class);
            if (gpsDir != null && gpsDir.getGeoLocation() != null) {
                exifInfo.put("latitude", gpsDir.getGeoLocation().getLatitude());
                exifInfo.put("longitude", gpsDir.getGeoLocation().getLongitude());
            }

        } catch (Exception e) {
            // EXIF读取失败不影响主流程
            exifInfo.put("error", "Failed to read EXIF: " + e.getMessage());
        }
        return exifInfo;
    }

    /**
     * 处理图片（去除EXIF、添加水印）
     */
    public byte[] processImage(InputStream inputStream, String format, boolean removeExif) throws IOException {
        byte[] imageData = inputStream.readAllBytes();
        
        // 提取EXIF信息（如果需要保存）
        Map<String, Object> exifInfo = null;
        if (!removeExif) {
            exifInfo = extractExifInfo(new ByteArrayInputStream(imageData));
        }

        // 重新编码图片（这会自动去除EXIF信息）
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageData));
        
        // 根据EXIF方向旋转图片
        if (exifInfo != null && exifInfo.containsKey("orientation")) {
            int orientation = (int) exifInfo.get("orientation");
            image = rotateByExifOrientation(image, orientation);
        }

        // 添加水印
        if (watermarkEnabled) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, format, baos);
            return addWatermark(new ByteArrayInputStream(baos.toByteArray()), format);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, format, baos);
        return baos.toByteArray();
    }

    /**
     * 根据EXIF方向旋转图片
     */
    private BufferedImage rotateByExifOrientation(BufferedImage image, int orientation) {
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage rotated;

        switch (orientation) {
            case 3: // 180度
                rotated = new BufferedImage(width, height, image.getType());
                Graphics2D g3 = rotated.createGraphics();
                g3.rotate(Math.PI, width / 2.0, height / 2.0);
                g3.drawImage(image, 0, 0, null);
                g3.dispose();
                return rotated;
            case 6: // 顺时针90度
                rotated = new BufferedImage(height, width, image.getType());
                Graphics2D g6 = rotated.createGraphics();
                g6.rotate(Math.PI / 2, height / 2.0, height / 2.0);
                g6.drawImage(image, 0, 0, null);
                g6.dispose();
                return rotated;
            case 8: // 逆时针90度
                rotated = new BufferedImage(height, width, image.getType());
                Graphics2D g8 = rotated.createGraphics();
                g8.rotate(-Math.PI / 2, width / 2.0, width / 2.0);
                g8.drawImage(image, 0, 0, null);
                g8.dispose();
                return rotated;
            default:
                return image;
        }
    }
}
