package com.example.crm.controller;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wecom")
public class WeComCallbackController {

    private static final Logger logger = LoggerFactory.getLogger(WeComCallbackController.class);

    @Value("${wechat-work.token:}")
    private String token;

    @Value("${wechat-work.aes-key:}")
    private String aesKey;

    @Value("${wechat-work.corp-id:}")
    private String corpId;

    @GetMapping(value = "/callback", produces = MediaType.TEXT_PLAIN_VALUE)
    public String callbackGet(@RequestParam("msg_signature") String msgSignature,
            @RequestParam("timestamp") String timestamp,
            @RequestParam("nonce") String nonce,
            @RequestParam(value = "echostr", required = false) String echostr) {
        logger.info("[GET] 收到企微回调请求 - msg_signature: {}, timestamp: {}, nonce: {}", msgSignature, timestamp, nonce);

        if (echostr == null || echostr.isEmpty()) {
            logger.info("[GET] 这是普通事件推送确认");
            return "success";
        }

        return processUrlVerification(msgSignature, timestamp, nonce, echostr);
    }

    @PostMapping(value = "/callback", produces = MediaType.TEXT_PLAIN_VALUE)
    public String callbackPost(@RequestParam("msg_signature") String msgSignature,
            @RequestParam("timestamp") String timestamp,
            @RequestParam("nonce") String nonce,
            @RequestParam(value = "echostr", required = false) String echostr) {
        logger.info("[POST] 收到企微回调请求 - msg_signature: {}, timestamp: {}, nonce: {}", msgSignature, timestamp, nonce);

        if (echostr == null || echostr.isEmpty()) {
            logger.info("[POST] 这是普通事件推送");
            return "success";
        }

        return processUrlVerification(msgSignature, timestamp, nonce, echostr);
    }

    private String processUrlVerification(String msgSignature, String timestamp, String nonce, String echostr) {
        logger.info("这是企微 URL 验证请求");

        String expectedSignature = verifySignature(msgSignature, timestamp, nonce, echostr);
        if (expectedSignature == null) {
            logger.error("签名验证异常");
            return "error";
        }

        if (!expectedSignature.equalsIgnoreCase(msgSignature)) {
            logger.error("签名验证失败 - Expected: {}, Actual: {}", expectedSignature, msgSignature);
            return "error";
        }

        logger.info("签名验证成功");

        String decryptedEchostr = decryptEchostr(echostr);
        if (decryptedEchostr == null) {
            logger.error("echostr 解密失败");
            return "error";
        }

        logger.info("解密成功，直接返回: {}", decryptedEchostr);
        return decryptedEchostr;
    }

    private String verifySignature(String signature, String timestamp, String nonce, String echostr) {
        try {
            String[] arr = new String[]{token, timestamp, nonce, echostr};
            Arrays.sort(arr);
            StringBuilder sb = new StringBuilder();
            for (String s : arr) {
                sb.append(s);
            }

            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(sb.toString().getBytes(StandardCharsets.UTF_8));

            StringBuilder hexStr = new StringBuilder();
            for (byte b : digest) {
                String hex = Integer.toHexString(b & 0xFF);
                if (hex.length() < 2) {
                    hexStr.append('0');
                }
                hexStr.append(hex);
            }

            return hexStr.toString().toLowerCase();
        } catch (Exception e) {
            logger.error("签名验证异常", e);
            return null;
        }
    }

    private String decryptEchostr(String echostr) {
        try {
            String key = aesKey + "=";

            byte[] encryptedBytes = Base64.getDecoder().decode(echostr);

            byte[] decrypted = aesDecrypt(encryptedBytes, key);

            if (decrypted.length < 20) {
                logger.error("解密内容太短: {}", decrypted.length);
                return null;
            }

            int msgLen = ByteBuffer.wrap(decrypted, 16, 4).getInt();
            logger.debug("解析的消息长度: {}", msgLen);

            if (msgLen < 0 || msgLen > 1024 || 16 + 4 + msgLen > decrypted.length) {
                logger.error("消息长度异常: {}", msgLen);
                return null;
            }

            String msg = new String(decrypted, 20, msgLen, StandardCharsets.UTF_8);
            logger.debug("提取的消息内容: {}", msg);

            return msg;
        } catch (Exception e) {
            logger.error("解密异常", e);
            return null;
        }
    }

    private byte[] aesDecrypt(byte[] encryptedData, String key) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(key);

        SecretKeySpec keySpec = new SecretKeySpec(keyBytes, "AES");

        Cipher cipher = Cipher.getInstance("AES/CBC/NoPadding");
        byte[] ivBytes = Arrays.copyOfRange(keyBytes, 0, 16);
        IvParameterSpec iv = new IvParameterSpec(ivBytes);

        cipher.init(Cipher.DECRYPT_MODE, keySpec, iv);

        return cipher.doFinal(encryptedData);
    }
}
