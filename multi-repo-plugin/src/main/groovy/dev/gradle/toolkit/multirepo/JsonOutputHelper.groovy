package dev.gradle.toolkit.multirepo

import groovy.json.JsonOutput

class JsonOutputHelper {
    static String encode(Object value) { JsonOutput.toJson(value) }
}
