package org.example.cloudstorage.core.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourcePathUtilTest {

    @Test
    void isFileNameValid_whenTypicalFileName_returnsTrue() {
        assertTrue(ResourcePathUtil.isFileNameValid("report.txt"));
    }

    @Test
    void isFileNameValid_whenNestedPath_returnsTrue() {
        assertTrue(ResourcePathUtil.isFileNameValid("docs/report.txt"));
    }

    @Test
    void isFileNameValid_whenNullInput_returnsFalse() {
        assertFalse(ResourcePathUtil.isFileNameValid(null));
    }

    @Test
    void isFileNameValid_whenEmptyString_returnsFalse() {
        assertFalse(ResourcePathUtil.isFileNameValid(""));
    }

    @Test
    void isFileNameValid_whenContainsSpace_returnsFalse() {
        assertFalse(ResourcePathUtil.isFileNameValid("my report.txt"));
    }

    @Test
    void isFileNameValid_whenContainsQuestionMark_returnsFalse() {
        assertFalse(ResourcePathUtil.isFileNameValid("report?.txt"));
    }

    @Test
    void isFileNameValid_whenStartsWithSlash_returnsFalse() {
        assertFalse(ResourcePathUtil.isFileNameValid("/report.txt"));
    }

    @Test
    void isFileNameValid_whenEndsWithSlash_returnsFalse() {
        assertFalse(ResourcePathUtil.isFileNameValid("report/"));
    }

    @Test
    void getType_whenPathEndsWithSlash_returnsDirectory() {
        assertEquals(ResourceType.DIRECTORY, ResourcePathUtil.getType("docs/"));
    }

    @Test
    void getType_whenPathHasNoTrailingSlash_returnsFile() {
        assertEquals(ResourceType.FILE, ResourcePathUtil.getType("docs"));
    }

    @Test
    void getResourceName_whenNestedFilePath_returnsFileName() {
        assertEquals("report.txt", ResourcePathUtil.getResourceName("user/docs/report.txt"));
    }

    @Test
    void getResourcePath_whenNestedFilePath_returnsParentPath() {
        assertEquals("docs", ResourcePathUtil.getResourcePath("user/docs/report.txt"));
    }
}