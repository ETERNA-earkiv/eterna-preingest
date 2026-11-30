package se.eterna.ingest.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Modell för descriptive_metadata_schema.yaml — styr vilka fält som accepteras i API och UI.
 */
@JsonIgnoreProperties({"_defs"})
public record PreservationMetadataSchemaDefinition(
        List<DescriptiveMetadataSchemaDefinition.RecordGroup> recordsList
) {

    // TODO: fix schemadefinition
//    public record RecordGroup(
//            List<TypeConfig> records
//    ) {
//    }
//
//    public record TypeConfig(
//            String metadataType,
//            Label label,
//            String rootElement,
//            String wrapperElement,
//            String namespace,
//            List<FieldDefinition> fields
//    ) {
//    }
//
//    public record Label(String sv, String en) {
//        public String forLocale(String lang) {
//            return "sv".equals(lang) ? sv : en;
//        }
//    }
//
//    public record FieldDefinition(
//            String name,
//            FieldType type,
//            boolean required,
//            Label label,
//            List<String> values  // För enum-typ
//    ) {
//        public FieldDefinition {
//            if (values == null) values = List.of();
//        }
//    }
//
//    public enum FieldType {
//        string, text, date, datetime, integer, decimal, bool, email, url, enumeration
//    }
}
