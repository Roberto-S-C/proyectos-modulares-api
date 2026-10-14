package mx.udg.cucei.proyectosmodulares.integration.fileStorage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URL;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class S3Service {
    // S3 accepts at most 1000 keys per DeleteObjects request
    private static final int MAX_KEYS_PER_DELETE = 1000;

    private final S3Presigner s3Presigner;
    private final S3Client s3Client;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;
    @Value("${aws.s3.presign-duration-seconds}")
    private Long presignDuration;

    public URL createPresignedUrl (String keyName, String mimeType, Long size) {
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(keyName)
                .contentType(mimeType)
                .contentLength(size)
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

    /**
     * Best-effort bulk delete, same as deleteObject: failures are only logged, leaving the
     * objects orphaned for later cleanup.
     */
    /**
     * Best-effort delete of every object under a "directory". The prefix should end with "/", or
     * "projects/1" would also match "projects/12/...".
     */
    public void deleteObjectsWithPrefix(String prefix) {
        List<String> keyNames = new ArrayList<>();
        try {
            s3Client.listObjectsV2Paginator(ListObjectsV2Request.builder()
                            .bucket(bucketName)
                            .prefix(prefix)
                            .build())
                    .contents()
                    .forEach(object -> keyNames.add(object.key()));
        }
        catch (SdkException e) {
            log.warn("Unable to list S3 objects under '{}': {}", prefix, e.getMessage());
            return;
        }
        deleteObjects(keyNames);
    }

    public void deleteObjects(List<String> keyNames) {
        for (int start = 0; start < keyNames.size(); start += MAX_KEYS_PER_DELETE) {
            List<ObjectIdentifier> objects = keyNames.subList(start, Math.min(start + MAX_KEYS_PER_DELETE, keyNames.size())).stream()
                    .map(keyName -> ObjectIdentifier.builder().key(keyName).build())
                    .toList();
            try {
                DeleteObjectsResponse response = s3Client.deleteObjects(DeleteObjectsRequest.builder()
                        .bucket(bucketName)
                        .delete(Delete.builder().objects(objects).quiet(true).build())
                        .build());
                response.errors().forEach(error ->
                        log.warn("Unable to delete S3 object '{}': {}", error.key(), error.message()));
            }
            catch (SdkException e) {
                log.warn("Unable to delete {} S3 objects: {}", objects.size(), e.getMessage());
            }
        }
    }
}
