package mx.udg.cucei.proyectosmodulares.integration.fileStorage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mx.udg.cucei.proyectosmodulares.dto.UploadFileDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URL;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class S3Service {

    private final S3Presigner s3Presigner;
    private final S3Client s3Client;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;
    @Value("${aws.s3.presign-duration-seconds}")
    private Long presignDuration;

    public URL createPresignedUrl (String keyName, UploadFileDto file) {
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(keyName)
                .contentType(file.mimeType())
                .contentLength(file.size())
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(presignDuration))
                .putObjectRequest(objectRequest)
                .build();

        PresignedPutObjectRequest presignedRequest = s3Presigner.presignPutObject(presignRequest);
        return presignedRequest.url();
    }

    /**
     * Best-effort cleanup of a superseded object (e.g. the previous key a re-uploaded file used
     * to live at). Never blocks the caller - a failure here shouldn't stop a new upload from
     * proceeding, it just leaves an orphaned object behind for later cleanup.
     */
    public void deleteObject(String keyName) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(keyName)
                    .build());
        }
        catch (SdkException e) {
            log.warn("Unable to delete superseded S3 object '{}': {}", keyName, e.getMessage());
        }
    }
}
