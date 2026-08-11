package com.example.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.DataOutputStream;
import java.io.InputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

@Service
public class ClamAVScannerService {

    // ១. កំណត់តម្លៃ Constant CHUNK_SIZE (2048 bytes)
    private static final int CHUNK_SIZE = 2048;

    // ២. អាន Host/Port តាម application.properties (បើគ្មាន default យក localhost:3310)
    @Value("${clamav.host:localhost}")
    private String clamavHost;

    @Value("${clamav.port:3310}")
    private int clamavPort;

    public ScanResult scanFile(MultipartFile file) {
        try (Socket socket = new Socket(clamavHost, clamavPort);
             DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
             InputStream is = file.getInputStream()) {

            // កំណត់ពេលកំណត់ Timeout (៣០ វិនាទី)
            socket.setSoTimeout(30000);

            // ផ្ញើ Command "zINSTREAM" ទៅកាន់ ClamAV
            dos.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
            dos.flush();

            byte[] buffer = new byte[CHUNK_SIZE];
            int read;
            while ((read = is.read(buffer)) != -1) {
                dos.writeInt(read);          // ផ្ញើ ទំហំ chunk
                dos.write(buffer, 0, read);  // ផ្ញើ ទិន្នន័យ chunk
            }

            // ផ្ញើ chunk ទំហំ 0 ដើម្បីប្រាប់ថាចប់ stream
            dos.writeInt(0);
            dos.flush();

            // អានចម្លើយត្រឡប់មកវិញពី ClamAV
            InputStream responseIs = socket.getInputStream();
            byte[] responseBytes = responseIs.readAllBytes();
            String response = new String(responseBytes, StandardCharsets.UTF_8).trim();

            if (response.endsWith("OK")) {
                return new ScanResult(true, "File ស្អាត គ្មានវីរុសទេ។");
            } else if (response.contains("FOUND")) {
                return new ScanResult(false, "រកឃើញវីរុស៖ " + response);
            } else {
                return new ScanResult(false, "មានកំហុសក្នុងការស្កែន៖ " + response);
            }

        } catch (Exception e) {
            return new ScanResult(false, "មិនអាចស្កែនបានទេ៖ " + e.getMessage());
        }
    }

    public static record ScanResult(boolean isClean, String message) {}
}