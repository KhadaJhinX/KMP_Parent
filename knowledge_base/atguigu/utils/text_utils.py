import re
import unicodedata


def normalize_item_name(name: str) -> str:
    """统一商品名写法：全角转半角、压缩连续空白、去除首尾空白
    只做归一化，保留词间空格，避免“RS PRO 12”被压成不可读的“RSPRO12”
    """
    if not name:
        return ""
    # NFKC会把全角字母、数字、符号以及全角空格（U+3000）统一成半角
    normalized = unicodedata.normalize("NFKC", str(name))
    # 换行、制表符、连续空格统一压成一个半角空格
    return re.sub(r"\s+", " ", normalized).strip()
