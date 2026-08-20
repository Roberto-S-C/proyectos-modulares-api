package mx.udg.cucei.proyectosmodulares.integration.cloudFront;

import jakarta.annotation.PostConstruct;
import org.bouncycastle.openssl.PEMKeyPair;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.cloudfront.CloudFrontUtilities;
import software.amazon.awssdk.services.cloudfront.model.CustomSignerRequest;
import software.amazon.awssdk.services.cloudfront.url.SignedUrl;

import java.io.StringReader;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.time.Instant;

@Service
public class CloudFrontService {

    private static final CloudFrontUtilities CLOUD_FRONT_UTILITIES = CloudFrontUtilities.create();

    @Value("${aws.cloudfront.domain}")
    private String cloudFrontDomain;
    @Value("${aws.cloudfront.keyPairId}")
    private String cloudFrontKeyPairId;
    @Value("${aws.cloudfront.privateKey}")
    private String cloudFrontPrivateKey;

    private PrivateKey signingKey;

    @PostConstruct
    void loadSigningKey() throws Exception {
        StringReader stringReader = new StringReader(cloudFrontPrivateKey);
        PEMParser pemParser = new PEMParser(stringReader);

        Object parsedObject = pemParser.readObject();
        pemParser.close();

        PEMKeyPair pemKeyPair = (PEMKeyPair) parsedObject;

        JcaPEMKeyConverter converter = new JcaPEMKeyConverter();
        KeyPair keyPair = converter.getKeyPair(pemKeyPair);

        this.signingKey = keyPair.getPrivate();
    }

    public URL createFileUrl(int projectId, int fileId) {
        String resourceUrlPattern = "https://" + cloudFrontDomain + "/projects/" + projectId + "/" + fileId;
        Instant expirationDate = Instant.now().plusSeconds(300); // Five minutes before it expires

        CustomSignerRequest signerRequest = CustomSignerRequest.builder()
                .resourceUrl(resourceUrlPattern)
                .privateKey(signingKey)
                .keyPairId(cloudFrontKeyPairId)
                .expirationDate(expirationDate)
                .build();

        SignedUrl signedUrl = CLOUD_FRONT_UTILITIES.getSignedUrlWithCustomPolicy(signerRequest);

        try {
            return URI.create(signedUrl.url()).toURL();
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Unable to generate a valid signed URL", e);
        }
    }
}
