package se.eterna.ingest.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import se.eterna.ingest.config.DescriptiveMetadataSchemaDefinition;
import se.eterna.ingest.config.SchemaLoader;
import se.eterna.ingest.service.JsonSchemaConverter;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/schema")
@Tag(name = "Schema", description = "Hämta schemadefinitionen för UI-formulärsrendering")
public class SchemaController {

    private final SchemaLoader schemaLoader;
    private final JsonSchemaConverter jsonSchemaConverter;

    public SchemaController(SchemaLoader schemaLoader, JsonSchemaConverter jsonSchemaConverter) {
        this.schemaLoader = schemaLoader;
        this.jsonSchemaConverter = jsonSchemaConverter;
    }

    @GetMapping("descriptive-metadata")
    @Operation(summary = "Returnerar JSON Schema för beskrivande metadata")
    public List<List<Map<String, Object>>> getDescriptiveMetadataSchema() {
        DescriptiveMetadataSchemaDefinition schema = schemaLoader.getDescriptiveMetadataSchemaDefinition();
        return jsonSchemaConverter.convert(schema);
    }

    @GetMapping("preservation-metadata")
    @Operation(summary = "Returnerar JSON Schema för bevarande metadata")
    public List<List<Map<String, Object>>> getPreservationMetadataSchema() {
        DescriptiveMetadataSchemaDefinition schema = schemaLoader.getDescriptiveMetadataSchemaDefinition();
        return jsonSchemaConverter.convert(schema);
    }
}
