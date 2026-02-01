package ru.sergey310872.test_spring_boot;

import groovy.xml.XmlSlurper;
import groovy.xml.slurpersupport.GPathResult;
import groovy.xml.slurpersupport.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.FileReader;
import java.math.BigDecimal;
import java.net.URL;
import java.util.*;

@Service
public class XmlHandle {
    private static final Logger log = LoggerFactory.getLogger(XmlHandle.class);
    private List<Map.Entry<String, Object>> dataMap = new ArrayList<>();
    private Map<String, String> tableNames = new LinkedHashMap<>();

    public XmlHandle() {
        try {
            String urlString = "https://expro.ru/bitrix/catalog_export/export_Sai.xml";
            RestTemplate restTemplate = new RestTemplate();
            String reader = restTemplate.getForObject(urlString, String.class);

            System.setProperty("javax.xml.accessExternalDTD", "file,http");
            System.setProperty("javax.xml.accessExternalSchema", "file,http");

            XmlSlurper slurper = new XmlSlurper();
            slurper.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);

//            FileReader reader = new FileReader("response.xml");
//            GPathResult catalog = slurper.parse(reader);

            GPathResult catalog = slurper.parseText(reader);

            Iterator<Node> iterator = ((Node) catalog.getAt(0)).children().iterator();

            dataMap = getStructuredData(iterator);

            getQueryCreateTables(dataMap, null);

            log.info("Загрузка данных завершена.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public ArrayList<String> getTableNames() {
        Set<String> tablesSet = tableNames.keySet();
        return new ArrayList<>(tablesSet);
    }

    public String getCreateQuery(String tableName) {
        return tableNames.get(tableName);
    }

    public List<Map.Entry<String, Object>> getDataByTableName(String tableName) {
        return findByTableName(tableName, dataMap);
    }

    private List<Map.Entry<String, Object>> findByTableName(String tableName, List<Map.Entry<String, Object>> dataMap) {
        List<Map.Entry<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Object> entry : dataMap) {
            if (entry.getValue() instanceof String) {
                continue;
            } else if (entry.getKey().equals(tableName)) {
                result.add(new AbstractMap.SimpleEntry<>(entry.getKey(), entry.getValue()));
            } else {
                result.addAll(findByTableName(tableName, (List<Map.Entry<String, Object>>) entry.getValue()));
            }
        }
        return result;
    }

    public static List<Map.Entry<String, Object>> getStructuredData(Iterator<Node> iterator) {
        List<Map.Entry<String, Object>> data = new ArrayList<>();
        while (iterator.hasNext()) {
            Node node = iterator.next();
            String name = node.name();
            Map<String, String> attributesMap = node.attributes();
            List<Map.Entry<String, Object>> listData = new ArrayList<>();
            if (name.equals("param")) {
                listData.add(new AbstractMap.SimpleEntry<>("offerId", node.parent().attributes().get("id")));
            }
            for (Map.Entry<String, String> entry : attributesMap.entrySet()) {
                listData.add(new AbstractMap.SimpleEntry<>(entry.getKey(), entry.getValue()));
            }
            Object value;
            List<Node> children = node.children();
            if (children != null && children.size() > 0) {
                Object ch = children.get(0);
                if (ch instanceof String) {
                    if (listData.isEmpty()) {
                        value = ch.toString();
                    } else {
                        listData.add(new AbstractMap.SimpleEntry<>("value", ch.toString()));
                        value = listData;
                    }
                } else {
                    Iterator<Node> iterator2 = children.iterator();
                    if (!listData.isEmpty()) {
                        listData.addAll(getStructuredData(iterator2));
                        value = listData;
                    } else {
                        value = getStructuredData(iterator2);
                    }
                }
                data.add(new AbstractMap.SimpleEntry<>(name, value));
            } else {
                if (!listData.isEmpty()) {
                    data.add(new AbstractMap.SimpleEntry<>(name, listData));
                }
            }
        }
        return data;
    }

    private String getQueryCreateTables(List<Map.Entry<String, Object>> dataMap, String tableNamParent) {
        String completedQuery = "";
        String query = "";
        String comma = "";
        boolean creatNewTable = false;
        if (tableNamParent != null) {
//            query += String.format("DROP TABLE IF EXISTS %s;", tableNamParent);
//            query += String.format("\nCREATE TABLE %s (", tableNamParent);
            query += String.format("CREATE TABLE IF NOT EXISTS %s (", tableNamParent);
        }
        for (Map.Entry<String, Object> entry : dataMap) {
            String tableName = entry.getKey();
            Object value = entry.getValue();
            if (value instanceof ArrayList<?>) {
                completedQuery = getQueryCreateTables((ArrayList<Map.Entry<String, Object>>) value, tableName);
            } else {
                String fieldName = entry.getKey();
                query += String.format("%s\n   %s %s", comma, fieldName, detectType(entry.getValue().toString()));
                if (fieldName.equals("id")) {
                    query += " PRIMARY KEY";
                } else if (fieldName.matches("[A-Za-z]*Id$")) {
                    String linkedTableName = fieldName.substring(0, fieldName.length() - 2);
                    linkedTableName = linkedTableName.equals("parent") ? tableNamParent : linkedTableName;
                    query += ",\n   FOREIGN KEY (" + fieldName + ") REFERENCES " + linkedTableName + "(id)";
                }
                if (fieldName.equals("offerId")) {
                    query += " ON DELETE CASCADE";
                }
                comma = ",";
                creatNewTable = true;
            }
        }
        query += "\n);";
        if (creatNewTable) {
            tableNames.put(tableNamParent, query);
        }
        return completedQuery + "\n" + query;
    }

    public static String detectType(String str) {
        String result;
        if (str.matches("-?\\d+(\\.\\d+)?")) {
            BigDecimal bd = new BigDecimal(str);
            result = "integer";// (" + str.length() + ")";
        } else if (str.equals("true") || str.equals("false")) {
            Boolean bool = Boolean.valueOf(str);
            result = "boolean";
        } else {
            result = "varchar(" + 56000 + ")";
//            result = "varchar(" + (str.length() > 255 ? 56000 : 255) + ")";
        }
        return result;
    }
}
