package com.restoos.configuration;

import com.restoos.erp.inventory.service.InventoryService;
import com.restoos.identity.domain.StaffRole;
import com.restoos.identity.repository.StaffUserRepository;
import com.restoos.identity.service.StaffUserService;
import com.restoos.menu.domain.DietaryTag;
import com.restoos.menu.domain.MenuCategory;
import com.restoos.menu.service.MenuManagementService;
import com.restoos.tablemanagement.domain.DiningArea;
import com.restoos.tablemanagement.service.TableManagementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dev-only idempotent seeder loading The Urban Fork master data from RESTOOS-DEMO-DATA/MASTER-DATA/.
 * Never active in test or prod profiles; never imports QA invalid fixtures.
 */
@Component
@Profile("dev")
public class DevDemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDemoDataSeeder.class);
    private static final Path MASTER_DATA_DIR = Path.of("RESTOOS-DEMO-DATA", "MASTER-DATA");

    private final StaffUserRepository staffUserRepository;
    private final StaffUserService staffUserService;
    private final TableManagementService tableManagementService;
    private final MenuManagementService menuManagementService;
    private final InventoryService inventoryService;

    public DevDemoDataSeeder(
            StaffUserRepository staffUserRepository,
            StaffUserService staffUserService,
            TableManagementService tableManagementService,
            MenuManagementService menuManagementService,
            InventoryService inventoryService
    ) {
        this.staffUserRepository = staffUserRepository;
        this.staffUserService = staffUserService;
        this.tableManagementService = tableManagementService;
        this.menuManagementService = menuManagementService;
        this.inventoryService = inventoryService;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        seedStaffIfEmpty();
        Long actorId = staffUserRepository.findByUsernameIgnoreCase("owner")
                .map(u -> u.getId())
                .orElse(1L);
        seedInventoryIfEmpty(actorId);
        if (!Files.isDirectory(MASTER_DATA_DIR)) {
            log.info("RESTOOS-DEMO-DATA/MASTER-DATA not found; skipping demo master data seed");
            return;
        }
        seedAreasAndTablesIfEmpty(actorId);
        seedMenuIfEmpty(actorId);
    }

    private void seedInventoryIfEmpty(Long actorId) {
        if (!inventoryService.listItems().isEmpty()) {
            return;
        }
        inventoryService.createItem("ING-PNR-001", "Fresh Paneer Block", "KG",
                new BigDecimal("18.000"), new BigDecimal("5.000"), new BigDecimal("320.00"), actorId);
        inventoryService.createItem("ING-RICE-001", "Aged Basmati Rice", "KG",
                new BigDecimal("40.000"), new BigDecimal("10.000"), new BigDecimal("115.00"), actorId);
        inventoryService.createItem("ING-ATTA-001", "Whole Wheat Flour (Atta)", "KG",
                new BigDecimal("35.000"), new BigDecimal("10.000"), new BigDecimal("52.00"), actorId);
        inventoryService.createItem("ING-BTR-001", "Cultured Cooking Butter", "KG",
                new BigDecimal("12.000"), new BigDecimal("4.000"), new BigDecimal("540.00"), actorId);
        inventoryService.createItem("ING-LIME-001", "Fresh Lime", "KG",
                new BigDecimal("8.000"), new BigDecimal("3.000"), new BigDecimal("95.00"), actorId);
    }

    private void seedStaffIfEmpty() {
        createIfMissing("owner", "The Urban Fork Owner", "Owner@123", StaffRole.OWNER);
        createIfMissing("manager", "Floor Manager", "Manager@123", StaffRole.MANAGER);
        createIfMissing("kitchen", "Head Chef", "Kitchen@123", StaffRole.KITCHEN_STAFF);
        createIfMissing("waiter", "Floor Waiter", "Waiter@123", StaffRole.WAITER);
        createIfMissing("cashier", "Counter Cashier", "Cashier@123", StaffRole.CASHIER);
    }

    private void createIfMissing(String username, String fullName, String rawPassword, StaffRole role) {
        if (staffUserRepository.findByUsernameIgnoreCase(username).isEmpty()) {
            staffUserService.createStaff(username, fullName, rawPassword, role, null);
        }
    }

    private void seedAreasAndTablesIfEmpty(Long actorId) throws IOException {
        if (!tableManagementService.listAreas().isEmpty() || !tableManagementService.listTables().isEmpty()) {
            return;
        }
        Map<String, Long> areaIdsByCode = new HashMap<>();
        for (List<String> row : readCsvRows(MASTER_DATA_DIR.resolve("dining-areas.csv"))) {
            String areaCode = row.get(0);
            String name = row.get(1);
            int displayOrder = Integer.parseInt(row.get(3));
            DiningArea created = tableManagementService.createArea(name, displayOrder, actorId);
            areaIdsByCode.put(areaCode, created.getId());
        }
        for (List<String> row : readCsvRows(MASTER_DATA_DIR.resolve("dining-tables.csv"))) {
            String tableCode = row.get(1);
            String areaCode = row.get(2);
            int capacity = Integer.parseInt(row.get(4));
            tableManagementService.createTable(tableCode, capacity, areaIdsByCode.get(areaCode), actorId);
        }
        log.info("Seeded {} dining areas and {} tables from RESTOOS-DEMO-DATA",
                areaIdsByCode.size(), tableManagementService.listTables().size());
    }

    private void seedMenuIfEmpty(Long actorId) throws IOException {
        if (!menuManagementService.listCategories().isEmpty()) {
            return;
        }
        Map<String, Long> categoryIdsByCode = new HashMap<>();
        for (List<String> row : readCsvRows(MASTER_DATA_DIR.resolve("menu-categories.csv"))) {
            String catCode = row.get(0);
            String name = row.get(1);
            int displayOrder = Integer.parseInt(row.get(3));
            MenuCategory created = menuManagementService.createCategory(name, displayOrder, actorId);
            categoryIdsByCode.put(catCode, created.getId());
        }
        int itemCount = 0;
        for (List<String> row : readCsvRows(MASTER_DATA_DIR.resolve("menu-items.csv"))) {
            String catCode = row.get(1);
            Long categoryId = categoryIdsByCode.get(catCode);
            if (categoryId == null) {
                continue;
            }
            String name = row.get(2);
            String description = row.get(3);
            BigDecimal price = new BigDecimal(row.get(5));
            DietaryTag tag = mapDietaryTag(row.get(6));
            boolean available = Boolean.parseBoolean(row.get(9));
            menuManagementService.createItem(
                    new MenuManagementService.SaveMenuItemCommand(
                            categoryId, name, description, price, tag, null, available),
                    null,
                    actorId
            );
            itemCount++;
        }
        log.info("Seeded {} menu categories and {} items from RESTOOS-DEMO-DATA",
                categoryIdsByCode.size(), itemCount);
    }

    private static DietaryTag mapDietaryTag(String raw) {
        if (raw == null) {
            return DietaryTag.VEG;
        }
        return switch (raw.trim().toUpperCase()) {
            case "VEGAN" -> DietaryTag.VEGAN;
            case "EGG", "EGGETARIAN" -> DietaryTag.EGG;
            case "NON_VEG", "NON-VEG", "NON_VEGETARIAN" -> DietaryTag.NON_VEG;
            default -> DietaryTag.VEG;
        };
    }

    private static List<List<String>> readCsvRows(Path csvPath) throws IOException {
        List<String> lines = Files.readAllLines(csvPath);
        List<List<String>> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            rows.add(parseCsvLine(line));
        }
        return rows;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }
}
