package com.cvconnect.selenium.jobad;

import java.util.HashMap;
import java.util.Map;

/**
 * InputDataParser – tiện ích phân tích chuỗi Input Data từ Excel.
 *
 * Định dạng Input Data trong Excel:
 * -----------------------------------------------------------------------
 * Organize (general)
 * title: Intern Game Developer
 * department: Kỹ thuật
 * position: Game Developer
 * level: Intern
 * num of recruits: 5
 *
 * Salary
 * method: Theo khoảng
 * salary from: 5000000
 * salary to: 10000000
 *
 * Other required fields are filled with valid values of that field
 * -----------------------------------------------------------------------
 *
 * Hoặc định dạng ngắn gọn (key=value;):
 * title=QA Engineer;department=IT;salaryMin=1000;
 *
 * Parser hỗ trợ cả hai định dạng và trả về Map<String, String>.
 *
 * Key mapping:
 *   "title"              ← "title:"
 *   "department"         ← "department:"
 *   "position"           ← "position:"
 *   "level"              ← "level:"
 *   "numberOfRecruits"   ← "num of recruits:" / "numberOfRecruits="
 *   "salaryMethod"       ← "method:"
 *   "salaryFrom"         ← "salary from:" / "salaryFrom=" / "salaryMin="
 *   "salaryTo"           ← "salary to:" / "salaryTo=" / "salaryMax="
 */
public class InputDataParser {

    private InputDataParser() {}

    /**
     * Phân tích chuỗi input data thành Map<String, String>.
     *
     * @param rawInput chuỗi input data thô từ cell Excel
     * @return Map chứa các cặp key-value
     */
    public static Map<String, String> parse(String rawInput) {
        Map<String, String> data = new HashMap<>();
        if (rawInput == null || rawInput.trim().isEmpty()) {
            return data;
        }

        String input = rawInput.trim();

        // Kiểm tra xem có phải định dạng key=value; không
        if (input.contains("=") && input.contains(";")) {
            parseKeyValueFormat(input, data);
        } else {
            // Định dạng dạng Excel tự nhiên (multiline key: value)
            parseNaturalFormat(input, data);
        }

        return data;
    }

    // -----------------------------------------------------------------
    // Định dạng key=value;key=value;
    // -----------------------------------------------------------------

    private static void parseKeyValueFormat(String input, Map<String, String> data) {
        String[] pairs = input.split(";");
        for (String pair : pairs) {
            pair = pair.trim();
            if (pair.isEmpty()) continue;
            int eqIdx = pair.indexOf('=');
            if (eqIdx < 0) continue;
            String key = pair.substring(0, eqIdx).trim();
            String val = pair.substring(eqIdx + 1).trim();
            String mappedKey = mapKey(key);
            data.put(mappedKey, val);
        }
    }

    // -----------------------------------------------------------------
    // Định dạng tự nhiên (dòng "key: value")
    // -----------------------------------------------------------------

    private static void parseNaturalFormat(String input, Map<String, String> data) {
        String[] lines = input.split("\\r?\\n");
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;

            // Bo qua dong sentinel "Other required fields are filled with valid values..."
            // va cac section header kieu "Organize (general)", "Salary", "HR info"...
            // Tat ca section header deu KHONG co dau ':' nen check nay du de skip chung.
            // KHONG dung startsWith de tranh vo tinh skip dong du lieu nhu:
            //   "salary from: 5000000", "description: ...", "requirements: ..."
            String lower = line.toLowerCase();
            if (lower.startsWith("other required") || lower.startsWith("other field")) {
                continue; // Chi skip dong sentinel ro rang nay
            }

            // Bo qua dong khong co dau ':' (section header thuan tuy)
            if (!line.contains(":")) continue;

            int colonIdx = line.indexOf(':');
            String rawKey = line.substring(0, colonIdx).trim().toLowerCase();
            String val    = line.substring(colonIdx + 1).trim();

            if (rawKey.isEmpty()) continue;

            String mappedKey = mapNaturalKey(rawKey);
            if (mappedKey != null) {
                data.put(mappedKey, val);
            }
        }
    }

    // -----------------------------------------------------------------
    // Ánh xạ key định dạng key=value
    // -----------------------------------------------------------------

    private static String mapKey(String key) {
        switch (key.toLowerCase().trim()) {
            case "title":             return "title";
            case "department":        return "department";
            case "position":          return "position";
            case "level":             return "level";
            case "numberofrecruits":
            case "numrecruits":       return "numberOfRecruits";
            case "salarymethod":      return "salaryMethod";
            case "salaryfrom":
            case "salarymin":         return "salaryFrom";
            case "salaryto":
            case "salarymax":         return "salaryTo";
            case "salaryfixed":
            case "fixedsalary":       return "salaryFixed";
            case "deadline":          return "deadline";
            case "description":       return "description";
            case "requirements":      return "requirements";
            case "benefits":          return "benefits";
            case "recruitmentprocess":return "recruitmentProcess";
            case "visibility":        return "visibility";
            // Cac key con thieu
            case "location":
            case "adlocation":
            case "worklocation":      return "location";
            case "jobtype":
            case "typeofwork":        return "jobType";
            case "industry":
            case "field":
            case "industrysector":    return "industry";
            case "hrpic":
            case "hrname":
            case "hr":                return "hrPic";
            case "currency":
            case "salarycurrency":    return "currency";
            default:                  return key;
        }
    }

    // -----------------------------------------------------------------
    // Ánh xạ key định dạng tự nhiên (tiếng Anh / tiếng Việt)
    // -----------------------------------------------------------------

    private static String mapNaturalKey(String rawKey) {
        switch (rawKey) {
            case "title":                          return "title";
            case "department":                     return "department";
            case "position":                       return "position";
            case "level":                          return "level";
            case "num of recruits":
            case "numberOfrecruits":
            case "number of recruits":             return "numberOfRecruits";
            case "method":                         return "salaryMethod";
            case "salary from":
            case "salaryfrom":                     return "salaryFrom";
            case "salary to":
            case "salaryto":
            case "salary to ":                     return "salaryTo";
            case "salary fixed":
            case "fixed salary":                   return "salaryFixed";
            case "deadline":                       return "deadline";
            case "description":                    return "description";
            case "requirements":                   return "requirements";
            case "benefits":                       return "benefits";
            case "recruitment process":
            case "recruitmentprocess":             return "recruitmentProcess";
            case "visibility":                     return "visibility";
            // --- KEY CON THIEU ---
            // Location / Dia diem lam viec
            case "location":
            case "ad location":
            case "work location":
            case "workplace":
            case "working location":               return "location";
            // Job type / Loai hinh cong viec
            case "jobtype":
            case "job type":
            case "type of work":
            case "work type":
            case "employment type":                return "jobType";
            // Industry / Nganh nghe
            case "industry":
            case "field":
            case "industry sector":
            case "sector":                         return "industry";
            // HR phu trach
            case "hrpic":
            case "hr pic":
            case "hr":
            case "hr name":
            case "name":                           return "hrPic";
            // Currency / Loai tien
            case "currency":
            case "salary currency":
            case "loai tien":                      return "currency";
            // Bỏ qua các key không xác định
            default:                               return null;
        }
    }
}
