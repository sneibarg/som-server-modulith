package org.springy.som.modulith.regex.internal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ExtractionCatalog {
    static final int SCHEMA_VERSION = 1;
    static final int CONTRACT_VERSION = 1;
    static final int MAX_PATTERN_LENGTH = 4096;
    static final Set<String> FLAGS = Set.of("IGNORECASE", "MULTILINE", "DOTALL", "ASCII");
    static final Set<String> STATUSES = Set.of("candidate", "active", "rejected", "retired");

    private static final List<Contract> CONTRACTS = List.of(
            c("prompt", "framing", "transport", "fullmatch", "", "", "", "line/strip", true, true),
            c("pager", "framing", "transport", "match", "", "", "", "line/strip", true, false),
            c("replace_existing", "framing", "login", "search", "", "", "", "line/strip", true, false),
            c("character_save_pending", "framing", "login", "match", "", "", "", "line/strip", true, false),
            c("authentication_rejected", "framing", "login", "match", "", "", "", "line/strip", true, false),
            c("command_name", "command_listing", "commands", "fullmatch", "", "", "", "line/strip", true, true),
            c("command_column_separator", "command_listing", "commands", "finditer", "", "", "", "line/preserve", true, false),
            c("command_listing_whitespace", "command_listing", "commands", "search", "", "", "", "line/strip", true, false),
            c("command_listing_symbol", "command_listing", "commands", "fullmatch", "", "", "", "line/strip", true, false),
            c("help_missing", "help", "help", "match", "", "", "", "line/strip", false, false),
            c("exit_header", "room", "room,exits", "fullmatch", "", "", "", "line/strip", true, true),
            c("compact_exits", "room", "room,exits", "fullmatch", "exits", "", "", "line/strip", true, false),
            c("furniture_presence", "room", "room,event", "fullmatch", "name,pose,detail", "", "", "line/strip", false, false),
            c("look_prefix", "room", "room,event", "match", "label,rest", "", "", "line/strip", false, false),
            c("presence", "room", "room,event", "search", "", "", "", "line/strip", false, false),
            c("peer", "navigation", "scan", "match", "direction", "", "", "line/strip", false, false),
            c("sighting", "navigation", "scan", "match", "name,place", "", "", "line/strip", false, false),
            c("nearby", "navigation", "scan", "match", "name,direction", "", "", "line/strip", false, false),
            c("no_exit", "navigation", "movement", "search", "", "", "", "line/strip", true, false),
            c("movement_refusal", "navigation", "movement", "search", "", "", "", "line/strip,frame/preserve", true, false),
            c("area", "area_catalog", "areas", "match", "levels,author,name", "", "levels,author", "line/strip", false, false),
            c("area_credit", "area_catalog", "areas", "fullmatch", "levels,author,name", "", "", "line/strip", false, false),
            c("area_row", "area_catalog", "areas", "match", "", "", "", "line/preserve", false, false),
            c("area_levels", "area_catalog", "areas", "fullmatch", "low,high", "low,high", "", "line/strip", false, false),
            c("who", "roster", "who", "match", "level,race,class_name,flags,name,title", "level", "", "line/strip", false, false),
            c("speech", "speech", "event", "fullmatch", "actor,channel,recipient,message", "", "recipient", "line/strip", false, false),
            c("named_speech", "speech", "event", "fullmatch", "actor,message", "", "", "line/strip", false, false),
            c("social", "social", "event", "match", "", "", "", "line/strip", false, false),
            c("social_catalog", "social", "event", "fullmatch", "", "", "", "line/strip", false, false),
            c("environment", "environment", "event", "fullmatch", "", "", "", "line/strip", false, false),
            c("background", "environment", "event", "search", "", "", "", "line/strip", false, false),
            c("arrival", "presence_event", "event", "fullmatch", "actor", "", "", "line/strip", false, false),
            c("departure", "presence_event", "event", "fullmatch", "actor", "", "", "line/strip", false, false),
            c("combat", "combat", "event", "fullmatch", "actor,action,target", "", "", "line/strip", false, false),
            c("fighting_you", "combat", "room,event", "match", "name", "", "", "line/strip", false, false),
            c("spell_notice", "combat", "event", "fullmatch", "", "", "", "line/strip", false, false),
            c("outcome", "combat", "event", "fullmatch", "", "", "", "line/strip", false, false),
            c("death", "combat", "event", "fullmatch", "name", "", "", "line/strip", false, false),
            c("experience", "combat", "event", "fullmatch", "amount", "amount", "", "line/strip", false, false),
            c("shared_reward", "combat", "event", "search", "", "", "", "line/strip,frame/preserve", false, false),
            c("negative", "command_feedback", "reply", "search", "", "", "", "line/strip", true, false),
            c("refusal", "command_feedback", "reply", "search", "", "", "", "line/strip,frame/preserve", true, false),
            c("consider_naked", "consider", "consider", "match", "name", "", "", "line/strip", true, false),
            c("consider_no_match", "consider", "consider", "match", "name", "", "", "line/strip", true, false),
            c("consider_easy_kill", "consider", "consider", "match", "name", "", "", "line/strip", true, false),
            c("consider_even", "consider", "consider", "match", "", "", "", "line/strip", true, false),
            c("consider_lucky", "consider", "consider", "match", "name", "", "", "line/strip", true, false),
            c("consider_laughs", "consider", "consider", "match", "name", "", "", "line/strip", true, false),
            c("consider_death", "consider", "consider", "match", "", "", "", "line/strip", true, false),
            c("consider_protected", "consider", "consider", "fullmatch", "", "", "", "line/strip", true, false),
            c("prompt_hit", "vitals", "transport", "search", "hit", "hit", "", "line/strip", false, false),
            c("score_level", "vitals", "score", "match", "level,age,hours", "level,age,hours", "", "line/strip", false, false),
            c("score_vitals", "vitals", "score", "fullmatch", "hit,max_hit", "hit,max_hit", "", "line/strip", false, false),
            c("score_exp", "vitals", "score", "fullmatch", "exp", "exp", "", "line/strip", false, false),
            c("score_position", "vitals", "score", "match", "position", "", "", "line/strip", false, false),
            c("score_lessons", "training", "score", "fullmatch", "practices,trains", "practices,trains", "", "line/strip", false, false),
            c("practice_skill_row", "training", "practice", "finditer", "name,percent", "percent", "", "line/preserve", false, false),
            c("training_reply_line", "training", "practice,train", "fullmatch", "", "", "", "line/strip", false, false),
            c("practice_sessions", "training", "practice", "fullmatch", "count", "count", "", "line/strip", false, false),
            c("training_sessions", "training", "train", "fullmatch", "count", "count", "", "line/strip", false, false),
            c("training_options", "training", "train", "fullmatch", "stats", "", "", "line/strip", false, false),
            c("training_maximum", "training", "train", "fullmatch", "stat", "", "", "line/strip", false, false),
            c("practice_already_learned", "training", "practice", "fullmatch", "name", "", "", "line/strip", false, false),
            c("practice_completed", "training", "practice", "fullmatch", "name", "", "", "line/strip", false, false),
            c("healer_menu_speaker", "healer", "heal", "fullmatch", "name", "", "", "line/strip", false, false),
            c("healer_menu_line", "healer", "heal", "fullmatch", "", "", "", "line/strip", false, false),
            c("provision_need", "provisions", "event,reply", "fullmatch", "need", "", "", "line/strip", false, false),
            c("provision_inventory_row", "inventory", "inventory,container", "fullmatch", "count,name", "count", "count", "line/strip", false, false),
            c("provision_equipment_row", "inventory", "equipment", "fullmatch", "slot,name", "", "", "line/strip", false, false),
            c("provision_container", "inventory", "container", "fullmatch", "short", "", "", "line/strip", false, false),
            c("provision_identify", "inventory", "identify", "fullmatch", "name,kind", "", "", "line/strip", false, false),
            c("gear_change", "inventory", "event,reply", "search", "", "", "", "line/strip,frame/preserve", false, false),
            c("exchange", "inventory", "event", "fullmatch", "actor,action,detail", "", "", "line/strip", false, false),
            c("equipment_zap", "inventory", "event", "fullmatch", "actor,detail,action", "", "", "line/strip", false, false),
            c("provision_liquid", "provisions", "identify", "fullmatch", "liquid", "", "", "line/strip", false, false),
            c("provision_contents", "provisions", "container", "fullmatch", "empty,color", "", "empty,color", "line/strip", false, false),
            c("provision_filled", "provisions", "fill", "fullmatch", "vessel,liquid,source", "", "", "line/strip", false, false),
            c("provision_shop_row", "trade", "list", "fullmatch", "level,price,quantity,name", "level,price", "", "line/strip", false, false),
            c("pet_shop_row", "trade", "list", "fullmatch", "level,price,name", "level,price", "", "line/strip", false, false),
            c("provision_bought", "trade", "buy", "fullmatch", "name,price", "price", "", "line/strip", false, false),
            c("provision_money", "wealth", "score", "fullmatch", "gold,silver", "gold,silver", "", "line/strip", false, false),
            c("wealth_worth", "wealth", "worth", "fullmatch", "gold,silver", "gold,silver", "", "line/strip", false, false),
            c("wealth_quote", "wealth", "value", "fullmatch", "silver,gold,name", "silver,gold", "", "line/strip", false, false));

    private static final Map<String, Contract> BY_NAME = index();

    private ExtractionCatalog() {
    }

    static Contract get(String name) {
        return BY_NAME.get(name);
    }

    static int size() {
        return CONTRACTS.size();
    }

    static List<Contract> contractsFor(String category, String context) {
        List<Contract> found = new ArrayList<>();
        for (Contract contract : CONTRACTS) {
            if (contract.category().equals(category) && (context == null || contract.contexts().contains(context))) {
                found.add(contract);
            }
        }
        return found;
    }

    private static Map<String, Contract> index() {
        Map<String, Contract> contracts = new LinkedHashMap<>();
        for (Contract contract : CONTRACTS) {
            contracts.put(contract.name(), contract);
        }
        return Map.copyOf(contracts);
    }

    private static Contract c(String name, String category, String contexts, String method, String fields, String integers, String optional, String inputs, boolean releaseOnly, boolean requiredAtLogin) {
        return new Contract(name, category, split(contexts), List.of(method), captures(fields, integers, optional), inputPairs(inputs), releaseOnly, requiredAtLogin);
    }

    private static List<CaptureFieldDocument> captures(String fields, String integers, String optional) {
        if (fields.isEmpty()) {
            return List.of();
        }
        Set<String> integerFields = Set.copyOf(split(integers));
        Set<String> optionalFields = Set.copyOf(split(optional));
        List<CaptureFieldDocument> captures = new ArrayList<>();
        for (String field : split(fields)) {
            CaptureFieldDocument capture = new CaptureFieldDocument();
            capture.setName(field);
            capture.setValueType(integerFields.contains(field) ? "integer" : "text");
            capture.setRequired(!optionalFields.contains(field));
            captures.add(capture);
        }
        return List.copyOf(captures);
    }

    private static List<InputPair> inputPairs(String spec) {
        List<InputPair> pairs = new ArrayList<>();
        for (String pair : split(spec)) {
            String[] parts = pair.split("/", 2);
            pairs.add(new InputPair(parts[0], parts[1]));
        }
        return List.copyOf(pairs);
    }

    private static List<String> split(String value) {
        if (value.isEmpty()) {
            return List.of();
        }
        return List.of(value.split(","));
    }

    record Contract(
            String name,
            String category,
            List<String> contexts,
            List<String> methods,
            List<CaptureFieldDocument> captures,
            List<InputPair> inputs,
            boolean releaseOnly,
            boolean requiredAtLogin) {
    }

    record InputPair(String scope, String normalization) {
    }
}
