package se.eterna.ingest.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

@Slf4j
@Component
public class SchemaLoader {

    @Value("${ingest.descriptive-metadata-schema-path:/config/descriptive_metadata_schema.yaml}")
    private String descriptiveMetadataSchemaPath;

    @Value("${ingest.preservation-metadata-schema-path:/config/preservation_metadata_schema.yaml}")
    private String preservationMetadataSchemaPath;

    @Getter
    private DescriptiveMetadataSchemaDefinition descriptiveMetadataSchemaDefinition;

    @Getter
    private PreservationMetadataSchemaDefinition preservationMetadataSchemaDefinition;

    @PostConstruct
    public void load() throws IllegalStateException, IOException {
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory())
                .findAndRegisterModules();

        var descriptiveMetadataRawTree = loadMetadataSchema(descriptiveMetadataSchemaPath, "descriptive_metadata_schema.yaml");
        descriptiveMetadataSchemaDefinition = mapper.convertValue(descriptiveMetadataRawTree, DescriptiveMetadataSchemaDefinition.class);
        logDescriptiveMetadataSchemaDefinitions(descriptiveMetadataSchemaDefinition);

        var preservationMetadataRawTree = loadMetadataSchema(preservationMetadataSchemaPath, "preservation_metadata_schema.yaml");
        preservationMetadataSchemaDefinition = mapper.convertValue(preservationMetadataRawTree, PreservationMetadataSchemaDefinition.class);
        logPreservationMetadataSchemaDefinitions(preservationMetadataSchemaDefinition);
    }

    private Object loadMetadataSchema(String schemaPath, String filename) throws IOException {
        Path path = Path.of(schemaPath);
        if (!Files.exists(path)) {
            throw new IllegalStateException(
                    filename + " saknas: " + path.toAbsolutePath() +
                            "\nMonteras via: -v /din/" + filename + ":" + schemaPath
            );
        }
        Yaml snakeYaml = new Yaml();
        Object rawTree;
        try (InputStream in = Files.newInputStream(path)) {
            rawTree = snakeYaml.load(in);
        }

        return rawTree;
    }

    private void logDescriptiveMetadataSchemaDefinitions(DescriptiveMetadataSchemaDefinition schema) {
        for (var recordGroup: schema.recordsList()) {
            var recordGroupString = new ArrayList<String>();
            var recordStrings = new ArrayList<String>();
            for (var schemaRecord: recordGroup.records()) {
                if (schemaRecord != null) {
                    recordGroupString.add(schemaRecord.metadataType());
                    recordStrings.add(String.format("Schema laddat i gruppen: metadataType=%s, recordFields=%d, rootElement=%s, wrapperElement=%s, namespace=%s",
                            schemaRecord.metadataType(),
                            schemaRecord.fields() != null ? schemaRecord.fields().size() : 0,
                            schemaRecord.rootElement(),
                            schemaRecord.wrapperElement(),
                            schemaRecord.namespace()));
                }
            }
            if (log.isInfoEnabled()) {
                log.info("Gruppschema laddat med metadatatyperna: {}.", String.join(", ", recordGroupString));
                for (var recordString: recordStrings) {
                    log.info(recordString);
                }
            }
        }
    }

    private void logPreservationMetadataSchemaDefinitions(PreservationMetadataSchemaDefinition schema) {
        // TODO: fix logging
//        for (var recordGroup: schema.recordsList()) {
//            var recordGroupString = new ArrayList<String>();
//            var recordStrings = new ArrayList<String>();
//            for (var schemaRecord: recordGroup.records()) {
//                if (schemaRecord != null) {
//                    recordGroupString.add(schemaRecord.metadataType());
//                    recordStrings.add(String.format("Schema laddat i gruppen: metadataType=%s, recordFields=%d, rootElement=%s, wrapperElement=%s, namespace=%s",
//                            schemaRecord.metadataType(),
//                            schemaRecord.fields() != null ? schemaRecord.fields().size() : 0,
//                            schemaRecord.rootElement(),
//                            schemaRecord.wrapperElement(),
//                            schemaRecord.namespace()));
//                }
//            }
//            if (log.isInfoEnabled()) {
//                log.info("Gruppschema laddat med metadatatyperna: {}.", String.join(", ", recordGroupString));
//                for (var recordString: recordStrings) {
//                    log.info(recordString);
//                }
//            }
//        }
    }

}
