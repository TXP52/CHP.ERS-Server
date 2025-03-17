package com.chp.chpers.constant;

public class FptAIIDConstant {
    private FptAIIDConstant() {
        throw new IllegalStateException("FptAIIDConstant Utility class");
    }

    public static class TypeNew {

        private TypeNew() {
            throw new IllegalStateException("TypeNew Utility class");
        }

        public static final String CCCD_CHIP_FRONT = "cccd_chip_front";
        public static final String CCCD_CHIP_BACK = "cccd_chip_back";
        public static final String CMND_09_FRONT = "cmnd_09_front";
        public static final String CMND_12_FRONT = "cmnd_12_front";
        public static final String CCCD_12_FRONT = "cccd_12_front";
        public static final String NEW_BACK = "new_back";
        public static final String OLD_BACK = "old_back";
        public static final String CHIP_BACK = "chip_back";
    }

    public static class Type {

        private Type() {
            throw new IllegalStateException("Type Utility class");
        }

        public static final String CHIP_FRONT = "chip_front";
        public static final String CHIP_BACK = "chip_back";
    }
}
