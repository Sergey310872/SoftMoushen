package ru.sergey310872.test_spring_boot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.sergey310872.test_spring_boot.repository.ShopRepository;

import java.util.*;

@Service
public class CreatorFromXML {
    private final PropertyVar propertyVar;
    private static final Logger log = LoggerFactory.getLogger(CreatorFromXML.class);
    private final ShopRepository shopRepository;
    private final XmlHandle xmlHandle;

    public CreatorFromXML(PropertyVar propertyVar, ShopRepository shopRepository, XmlHandle xmlHandle) {
        this.propertyVar = propertyVar;
        this.shopRepository = shopRepository;
        this.xmlHandle = xmlHandle;

        if (propertyVar.isBootApp()) {
            saveAllDataToDB();
        }
    }

    public String createTable(String tableName) {
        String query = xmlHandle.getCreateQuery(tableName);
        return shopRepository.updateQuery(query);
    }

    public void updateDB() {
        List<String> tableNames = xmlHandle.getTableNames();
        for (String tableName : tableNames) {
            List<Map.Entry<String, Object>> dataMap = xmlHandle.getDataByTableName(tableName);
            for (Map.Entry<String, Object> entry : dataMap) {
                Set<String> queryFields = new HashSet<>();
                String query = String.format("UPDATE %s\nSET", tableName);
                String id = "";
                String comma = "";
                List<Map.Entry<String, String>> arrayList = (List<Map.Entry<String, String>>) entry.getValue();
                for (Map.Entry<String, String> map : arrayList) {
                    if (map.getValue() instanceof String) {
                        if (queryFields.add(map.getKey())) {
                            query += String.format("%s\n   %s = '%s'", comma, map.getKey(), map.getValue());
                            comma = ",";
                            if (map.getKey().equals("id")) {
                                id = "'" + map.getValue() + "'";
                            }
                        } else {
                            log.warn("Попытка записать дублирующее поле в таблицу БД " + tableName + "->" + map.getKey() + ".");
                        }
                    }
                }
                query += String.format("\nWHERE id = %s;", id);
                if (id.equals("")) {
                    continue;
                }
                shopRepository.updateQuery(query);
//                log.info("Обновлена запись в таблице " + tableName + " по id = " + id + ".");
            }
        }
    }

    public void updateDB(String tableName) {
        List<Map.Entry<String, Object>> dataMap = xmlHandle.getDataByTableName(tableName);
        for (Map.Entry<String, Object> entry : dataMap) {
            Set<String> queryFields = new HashSet<>();
            String paramName = "(";
            String paramValue = "(";
            String paramUpdate = "\nON CONFLICT (id) DO UPDATE SET ";
            String query = String.format("INSERT INTO %s", tableName);
            String comma = "";
            List<Map.Entry<String, String>> arrayList = (List<Map.Entry<String, String>>) entry.getValue();
            for (Map.Entry<String, String> map : arrayList) {
                if (map.getValue() instanceof String) {
                    if (queryFields.add(map.getKey())) {
                        paramName += comma + map.getKey();
                        paramValue += comma + "'" + map.getValue() + "'";
                        paramUpdate += comma + "\n" + map.getKey() + " = '" + map.getValue() + "'";
                        comma = ",";
                    } else {
                        log.warn("Попытка записать дублирующее поле в таблицу БД " + tableName + "->" + map.getKey() + ".");
                    }
                }
            }
            paramName += ")";
            paramValue += ")";
            if (!queryFields.contains("id")) {
                paramUpdate = "";
            }
            query += paramName + " VALUES " + paramValue + paramUpdate + ";";
            shopRepository.updateQuery(query);
        }
//        log.info("Обновлена запись в таблице: " + tableName + ".");
    }

    public void saveAllDataToDB() {
        List<String> tableNames = xmlHandle.getTableNames();
        int cont1 = 1;
        int cont2 = 0;
        while (cont1 != cont2) {
            cont1 = tableNames.size();
            List<String> tableNamesSkipped = new ArrayList<>();
            for (String tableName : tableNames) {
                try {
                    createTable(tableName);
                    updateDB(tableName);
                    log.info("Таблица " + tableName + " обновлена.");
                } catch (RuntimeException e) {
                    tableNamesSkipped.add(tableName);
                    log.error(e.getMessage());
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            }
            cont2 = tableNamesSkipped.size();
            tableNames = tableNamesSkipped;
        }
    }
}
