package com.dailyping.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 二维码生成服务：使用 ZXing。
 * 父母用微信扫一扫即可打开打卡链接，无需安装任何App。
 */
@Service
public class QrCodeService {

    private final String baseUrl;

    public QrCodeService(@Value("${dailyping.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /** 生成唯一的打卡Token */
    public String generateToken() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    /** 根据token构造打卡URL */
    public String buildCheckinUrl(String token) {
        return baseUrl + "/checkin/" + token;
    }

    /**
     * 生成二维码的Base64编码（直接嵌入HTML <img src="data:image/png;base64,...">）
     */
    public String generateQrCodeBase64(String text, int width, int height) {
        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            // 高容错：即使打印污损也能扫出
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
            hints.put(EncodeHintType.MARGIN, 2);

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, width, height, hints);
            BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (WriterException | IOException e) {
            throw new RuntimeException("二维码生成失败", e);
        }
    }

    /** 默认 320x320 二维码（打印效果良好，最小5cm×5cm） */
    public String generateQrCodeBase64(String text) {
        return generateQrCodeBase64(text, 320, 320);
    }
}
