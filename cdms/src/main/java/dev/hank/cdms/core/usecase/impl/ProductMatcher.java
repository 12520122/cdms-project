package dev.hank.cdms.core.usecase.impl;

import java.util.Set;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

final class ProductMatcher {
    private ProductMatcher() {}

    private static final Set<String> WRITE_ONLY = Set.of(
            "unitCode", "unitName", "serialType", "minInboundShelfLife", "minOutboundShelfLife",
            "isBarCode", "warehouseCategory", "isSensitive", "isIgnoreReceivedDate", "isIgnoreIRId",
            "productTaxCode", "productTaxName", "taxRate", "productLife");

    // A confirmed write covers write-only fields. After a timeout require full evidence.
    static boolean matches(JsonNode desired, JsonNode actual, boolean acknowledged) {
        for (String name : desired.propertyNames()) {
            String field = name.equals("productUnits") && !actual.has(name) ? "units" : name;
            if (!actual.has(field) && acknowledged && WRITE_ONLY.contains(name)) {
                continue;
            }
            JsonNode expected = desired.get(name);
            if (field.equals("units") && acknowledged) {
                expected = readableUnits(expected);
            }
            if (!containsFields(expected, actual.get(field))) {
                return false;
            }
        }
        return true;
    }

    private static JsonNode readableUnits(JsonNode requestedUnits) {
        JsonNode units = requestedUnits.deepCopy();
        for (JsonNode unit : units) {
            if (unit instanceof ObjectNode fields) {
                fields.remove("baseUnitQty");
                fields.remove("isBaseUnit");
            }
        }
        return units;
    }

    private static boolean containsFields(JsonNode expected, JsonNode actual) {
        if (actual == null) {
            return false;
        }
        if (expected.isNumber() && actual.isNumber()) {
            return expected.decimalValue().compareTo(actual.decimalValue()) == 0;
        }
        if (expected.isObject() && actual.isObject()) {
            for (String field : expected.propertyNames()) {
                if (!containsFields(expected.get(field), actual.get(field))) {
                    return false;
                }
            }
            return true;
        }
        if (expected.isArray() && actual.isArray() && expected.size() == actual.size()) {
            for (int i = 0; i < expected.size(); i++) {
                if (!containsFields(expected.get(i), actual.get(i))) {
                    return false;
                }
            }
            return true;
        }
        return expected.equals(actual);
    }
}
