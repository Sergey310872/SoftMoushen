package ru.sergey310872.test_spring_boot.controllers;

import org.springframework.web.bind.annotation.*;
import ru.sergey310872.test_spring_boot.service.XmlHandle;
import ru.sergey310872.test_spring_boot.service.CreatorFromXML;

import java.util.ArrayList;

@RestController
@RequestMapping("/shop")
public class ShopController {
    private final CreatorFromXML creatorService;
    private final XmlHandle xmlHandle;

    public ShopController(CreatorFromXML creatorService, XmlHandle xmlHandle) {
        this.creatorService = creatorService;
        this.xmlHandle = xmlHandle;
    }

    /**
     * Возвращает названия таблиц из XML (currency, categories, offers)
     *
     * @return ArrayList
     */
    @GetMapping("/tables")
    public ArrayList<String> getTableNames() {
        return xmlHandle.getTableNames();
    }

    /**
     * Создает sql для создания таблиц динамически из XML
     *
     * @param String tableName
     * @return String
     */
    @PostMapping("/tables")
    public String getTableDDL(@RequestParam String tableName) {
        return creatorService.createTable(tableName);
    }

    /**
     * обновляет данные в таблицах бд
     * на основе Id
     * если поменялась структура выдает exception
     **/
    @PutMapping("/tables")
    public void update() {
        creatorService.updateDB();
    }

    /**
     * обновляет данные в таблицах бд
     * если поменялась структура выдает exception
     *
     * @param String tableName
     **/
    @PatchMapping("/tables")
    public void update(@RequestParam String tableName) {
        creatorService.updateDB(tableName);
    }
}
