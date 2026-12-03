package com.restoos.tablemanagement.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.restoos.shared.domain.DomainException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

/**
 * Generates ZXing QR PNG images for permanent table URLs (FR-002, OWN-08).
 */
@Component
public class QrCodeGenerator {

    private static final int DEFAULT_SIZE = 320;

    public byte[] generatePng(String content, int size) {
        if (content == null || content.isBlank()) {
            throw DomainException.badRequest("INVALID_QR_CONTENT", "QR content must not be blank");
        }
        int dimension = size > 0 ? size : DEFAULT_SIZE;
        Map<EncodeHintType, Object> hints = Map.of(
                EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN, 2
        );
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, dimension, dimension, hints);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Failed to generate ZXing QR PNG", ex);
        }
    }
}
