package com.bnc.livechat.server.util;

/**
 * 工具类测试用例
 */
public class ValidateUtilTest {

    public static void main(String[] args) {
//        testKindsOfPhoneNumber();
//        testExtraPhoneNumber();
//        testPatternPhoneNumber();

        testCheckFullName();

        Long uid = 343456L;
        System.out.println(uid % 100);
        System.out.println(uid % 100 <= -1);
    }

    /**
     * 校验纯数字格式
     */
    private static void testCheckFullName() {
        /**
         * 不能过滤掉的
         * 如620在中间
         * 1、08119620952
         *
         */
        String[] sample2 = new String[]{"a123","1234","3223f444","aascv"};

        for (String phoneNumber: sample2) {
            boolean result = ValidateUtil.checkFullName(phoneNumber);
            System.out.println(phoneNumber +  "  --->  " + result);
        }
    }

    /**
     * 校验手机号格式
     */
    private static void testPatternPhoneNumber() {
        /**
         * 不能过滤掉的
         * 如620在中间
         * 1、08119620952
         *
         */
        String[] sample2 = new String[]{"aabbcc"};

        for (String phoneNumber: sample2) {
            boolean result = ValidateUtil.checkPhoneNumberFormat(phoneNumber);
            System.out.println(phoneNumber +  "  --->  " + result);
        }
    }

    private static void testExtraPhoneNumber() {
        /**
         * 不能过滤掉的
         * 如620在中间
         * 1、08119620952
         *
         */
        String[] sample2 = new String[]{"08119620952"};

        for (String phoneNumber: sample2) {
            String result = ValidateUtil.removeMobilePrefix(phoneNumber);
            String resultV2 = ValidateUtil.removeMobilePrefixV2(phoneNumber);
            System.out.println(phoneNumber +  "  --->  " + result + "  " + resultV2);
        }
    }

    private static void testKindsOfPhoneNumber() {
        /**
         * 应该要过滤掉的
         * 1、08119185952
         * 2、628119185953
         * 3、+6281118185953
         * 4、0811 19113504/+62 811 19185953（通讯录复制）
         * 5、+62 812-1212-3348（whatsapp复制）
         */
        String[] sample = new String[]{"08119185952","628119185953","+6281118185953","0811 19113504","+62 811 19185953","+62 812-1212-3348","0628119185953","620-8119185953"};

        for (String phoneNumber: sample) {
            String result = ValidateUtil.removeMobilePrefix(phoneNumber);
            String resultV2 = ValidateUtil.removeMobilePrefixV2(phoneNumber);
            System.out.println(phoneNumber +  "  --->  " + result + "  " + resultV2);
        }

        System.out.println("*************** split line *****************");
    }
}
