package com.ruoyi.common.constant;

/**
 * 缓存的Key常量
 */
public class CacheConstants {
    /**
     * 登录用户Redis Key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";
    /**
     * 验证码Redis Key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";
    /**
     * 参数管理Cache Key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";
    /**
     * 字典管理Cache Key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";
    /**
     * 防重提交Cache Key
     */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";
    /**
     * 限流Cache Key
     */
    public static final String RATE_LIMIT_KEY = "rate_limit:";
    /**
     * 登录账户密码错误次数Cache Key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";
}