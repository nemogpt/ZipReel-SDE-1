package org.machinecoding.utils;

public class ValidationUtil {
    public static void isBlankOrNull(String str) {
        if(str == null || str.trim().isEmpty()){
            throw new IllegalArgumentException("Blank or null string");
        }
    }
}
