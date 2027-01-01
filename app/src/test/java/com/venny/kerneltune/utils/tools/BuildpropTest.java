package com.venny.kerneltune.utils.tools;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class BuildpropTest {

    @Test
    public void parseGetpropOutputSortsAndHandlesEmptyValues() {
        String raw = "[ro.product.model]: [SM-J200GU]\n"
                + "[dalvik.vm.heapsize]: [256m]\n"
                + "[empty.prop]: []\n"
                + "malformed line\n";

        LinkedHashMap<String, String> parsed = Buildprop.parseGetpropOutput(raw);

        assertEquals(Arrays.asList("dalvik.vm.heapsize", "empty.prop", "ro.product.model"),
                new ArrayList<>(parsed.keySet()));
        assertEquals("256m", parsed.get("dalvik.vm.heapsize"));
        assertEquals("", parsed.get("empty.prop"));
        assertEquals("SM-J200GU", parsed.get("ro.product.model"));
    }

    @Test
    public void updatePropContentAddsUpdatesAndDeletesCleanly() {
        String initial = "# comment\na.prop=1\nb.prop=2\n";
        String updated = Buildprop.updatePropContent(initial, "b.prop", "20");
        assertEquals("a.prop=1\nb.prop=20", updated);

        String added = Buildprop.updatePropContent(updated, "c.prop", "hello=world");
        assertEquals("a.prop=1\nb.prop=20\nc.prop=hello=world", added);

        String deleted = Buildprop.updatePropContent(added, "a.prop", null);
        assertEquals("b.prop=20\nc.prop=hello=world", deleted);
        assertFalse(deleted.contains("a.prop"));
    }
}
