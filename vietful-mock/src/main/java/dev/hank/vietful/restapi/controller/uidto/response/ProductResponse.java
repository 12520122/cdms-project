package dev.hank.vietful.restapi.controller.uidto.response;

import com.fasterxml.jackson.annotation.JsonValue;
import tools.jackson.databind.JsonNode;

public record ProductResponse(@JsonValue JsonNode data) {}
