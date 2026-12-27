package org.openats.infrastructure.security;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.openats.common.model.PageQueryDTO;
import org.openats.modules.file.controller.FileAdminController;
import org.openats.modules.file.dto.FileQueryDTO;
import org.openats.modules.notification.message.controller.MessageAdminController;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.system.config.controller.ConfigController;
import org.openats.modules.system.config.controller.SettingsAdminController;
import org.openats.modules.system.config.dto.ConfigCreateDTO;
import org.openats.modules.system.config.service.ConfigService;
import org.openats.modules.system.dictionary.controller.DictionaryController;
import org.openats.modules.system.dictionary.dto.DictionaryQueryDTO;
import org.openats.modules.system.dictionary.vo.DictionaryDataVO;
import org.openats.modules.system.dictionary.vo.DictionaryVO;
import org.openats.modules.system.health.controller.HeartbeatController;
import org.openats.modules.system.health.dto.HeartbeatRecordQueryDTO;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

class SupportAccessPostgresTest extends ManagementPostgresFixture {
    private static final String KEY = "fixture_41000";
    private static final String POLICY = "LEVEL3_PROTECT_CONFIG";

    @AfterEach
    void removeSupportRows() {
        db.update("DELETE FROM t_dict_data WHERE dict_data_id BETWEEN 41101 AND 41103");
        db.update("DELETE FROM t_dict WHERE dict_id BETWEEN 41001 AND 41003");
        db.update("DELETE FROM t_file WHERE file_id BETWEEN 42001 AND 42004");
        db.update("DELETE FROM t_message WHERE message_id BETWEEN 43001 AND 43005");
        db.update("DELETE FROM t_heart_beat_record WHERE heart_beat_record_id BETWEEN 44001 AND 44003");
        if (db.update("DELETE FROM t_config WHERE lower(config_key)=?", KEY) != 0) {
            bean(ConfigService.class).configReload("");
        }
    }

    @Test
    void configCreationProtectsReservedKeysAndRefreshesCache() {
        var settings = bean(SettingsAdminController.class);
        var reader = bean(ConfigController.class);
        var form = new ConfigCreateDTO();
        form.setConfigName("Fixture");
        form.setConfigKey(KEY);
        form.setConfigValue("first");
        var before = versions();
        login(40001, false, "support:config:query");
        assertThrows(AccessDeniedException.class, () -> settings.addConfig(form));
        assertNull(reader.queryByKey(KEY).getData());
        assertEquals(before, versions());

        login(40002, false, "support:config:add");
        assertTrue(settings.addConfig(form).getOk());
        assertThrows(AccessDeniedException.class, () -> reader.queryByKey(KEY));
        assertEquals("first", db.queryForObject("SELECT config_value FROM t_config WHERE config_key=?", String.class, KEY));
        var created = versions();
        assertEquals(before.size() + 1, created.size());
        assertTrue(created.containsAll(before));

        form.setConfigKey("FIXTURE_41000");
        form.setConfigValue("second");
        assertEquals(30003, settings.addConfig(form).getCode());
        form.setConfigKey(POLICY);
        assertEquals(30005, settings.addConfig(form).getCode());
        login(40001, false, "support:config:query");
        assertEquals("first", reader.queryByKey("FIXTURE_41000").getData().getConfigValue());
        var denied = reader.queryByKey(POLICY);
        assertEquals(30005, denied.getCode());
        assertNull(denied.getData());
        login(40003, true);
        assertEquals(30003, settings.addConfig(form).getCode());
        String original = db.queryForObject("SELECT config_value FROM t_config WHERE lower(config_key)=lower(?)",
                String.class, POLICY);
        assertTrue(original.equals(reader.queryByKey(POLICY).getData().getConfigValue()));
        assertEquals(created, versions());
    }

    @Test
    void onlyAdministratorCanCreateMissingPolicy() {
        var settings = bean(SettingsAdminController.class);
        var reader = bean(ConfigController.class);
        var service = bean(ConfigService.class);
        String policy = "level3_protect_config";
        String value = db.queryForObject("SELECT config_value FROM t_config WHERE config_key=?", String.class, policy);
        var form = new ConfigCreateDTO();
        form.setConfigName("Fixture policy");
        form.setConfigKey(policy);
        form.setConfigValue(value);
        // Model initial installation without changing the baseline or discarding its policy row.
        assertEquals(1, db.update("UPDATE t_config SET config_key='fixture_saved_policy' WHERE config_key=?", policy));
        try {
            service.configReload("");
            var before = versions();
            login(40002, false, "support:config:add");
            assertEquals(30005, settings.addConfig(form).getCode());
            assertEquals(before, versions());
            login(40003, true);
            assertNull(reader.queryByKey(policy).getData());
            assertTrue(settings.addConfig(form).getOk());
            var after = versions();
            assertEquals(before.size() + 1, after.size());
            assertTrue(after.containsAll(before));
            assertEquals(value, reader.queryByKey(policy).getData().getConfigValue());
        } finally {
            db.update("DELETE FROM t_config WHERE config_key=?", policy);
            db.update("UPDATE t_config SET config_key=? WHERE config_key='fixture_saved_policy'", policy);
            service.configReload("");
        }
    }

    private void seedDictionaries() {
        db.update("""
                INSERT INTO t_dict (dict_id, dict_code, dict_name, disabled_flag)
                VALUES (41001,'ScopeA','A',false), (41002,'ScopeB','B',true), (41003,'Other','C',false)
                """);
        db.update("""
                INSERT INTO t_dict_data (dict_data_id, dict_id, data_value, data_label, sort_order, disabled_flag)
                VALUES (41101,41001,'a','First',1,false), (41102,41001,'b','Second',2,true),
                       (41103,41002,'a','Third',3,false)
                """);
    }

    @Test
    void sharedDictionaryCatalogDistinguishesDisabledEntries() throws Exception {
        seedDictionaries();
        var before = versions();
        for (String endpoint : List.of("getAllDict", "getAllDictData")) {
            mvc.perform(get("/support/dict/" + endpoint))
                    .andExpect(jsonPath("$.code").value(30007)).andExpect(jsonPath("$.data").doesNotExist());
        }
        login(40001, false);
        var dict = bean(DictionaryController.class);
        assertEquals(List.of(41001L, 41003L), dict.getAllDict().getData().stream()
                .map(DictionaryVO::getDictId).sorted().toList());
        // The shared item list retains both disabled flags for the client to interpret.
        var items = dict.getAll().getData();
        assertEquals(List.of(41103L, 41102L, 41101L), items.stream().map(DictionaryDataVO::getDictDataId).toList());
        assertTrue(items.get(0).getDictDisabledFlag());
        assertFalse(items.get(0).getDisabledFlag());
        assertEquals("ScopeB", items.get(0).getDictCode());
        assertFalse(items.get(1).getDictDisabledFlag());
        assertTrue(items.get(1).getDisabledFlag());
        assertThrows(AccessDeniedException.class, () -> dict.queryDictData(41001L));
        assertEquals(before, versions());
    }

    @Test
    void dictionaryQueriesRequireSeparateActions() {
        seedDictionaries();
        var before = versions();
        var dict = bean(DictionaryController.class);
        var query = page(new DictionaryQueryDTO());
        query.setKeywords("scope");
        query.setDisabledFlag(false);
        login(40001, false, "support:dict:query");
        var active = dict.queryPage(query).getData();
        assertEquals(1L, active.getTotal());
        assertEquals(41001L, active.getList().get(0).getDictId());
        query.setDisabledFlag(true);
        assertEquals(41002L, dict.queryPage(query).getData().getList().get(0).getDictId());
        assertThrows(AccessDeniedException.class, () -> dict.queryDictData(41001L));
        login(40002, false, "support:dictData:query");
        assertThrows(AccessDeniedException.class, () -> dict.queryPage(query));
        assertEquals(List.of(41102L, 41101L), dict.queryDictData(41001L).getData().stream()
                .map(DictionaryDataVO::getDictDataId).toList());
        assertTrue(dict.queryDictData(41003L).getData().isEmpty());
        assertEquals(before, versions());
    }

    @Test
    void fileSearchCrossesOwnersWithoutIssuingUrls() {
        db.update("""
                INSERT INTO t_file (file_id,folder_type,file_name,file_key,file_type,creator_id,creator_user_type,create_time)
                VALUES (42001,1,'Sample A','private/common/a','pdf',40001,1,'2025-01-01'),
                       (42002,1,'Sample B','private/common/b','pdf',40002,1,'2025-01-02'),
                       (42003,1,'Sample C','private/common/c','txt',40002,1,'2025-01-03'),
                       (42004,1,'Other','private/common/d','pdf',40002,1,'2025-01-04')
                """);
        var before = versions();
        var files = bean(FileAdminController.class);
        var query = page(new FileQueryDTO());
        query.setFileName("sample");
        query.setFileType("PDF");
        query.setPageSize(1L);
        login(40001, false);
        assertThrows(AccessDeniedException.class, () -> files.queryPage(query));
        login(40001, false, "support:file:query");
        var first = files.queryPage(query).getData();
        assertEquals(2L, first.getTotal());
        assertEquals(1, first.getList().size());
        var other = first.getList().get(0);
        assertEquals(42002L, other.getFileId());
        assertEquals(40002L, other.getCreatorId());
        assertNull(other.getFileUrl());
        query.setPageNum(2L);
        assertEquals(42001L, files.queryPage(query).getData().getList().get(0).getFileId());
        assertEquals(before, versions());
    }

    @Test
    void messageSearchFiltersRecipientsWithoutMarkingRead() {
        db.update("""
                INSERT INTO t_message (message_id,message_type,receiver_user_type,receiver_user_id,title,content,read_flag)
                VALUES (43001,1,1,40002,'B','Subject',false), (43002,1,1,40001,'A','Subject',false),
                       (43003,1,9,40002,'B','Subject',false), (43004,1,1,40002,'B','Subject',true),
                       (43005,1,1,40002,'B','Other',false)
                """);
        var before = versions();
        var messages = bean(MessageAdminController.class);
        var query = page(new MessageQueryDTO());
        query.setReceiverUserId(40002L);
        query.setReceiverUserType(1);
        query.setReadFlag(false);
        query.setSearchWord("subject");
        login(40001, false, "system:message:send");
        assertThrows(AccessDeniedException.class, () -> messages.query(query));
        login(40001, false, "system:message:query");
        var result = messages.query(query).getData();
        assertEquals(1L, result.getTotal());
        var row = result.getList().get(0);
        assertEquals(43001L, row.getMessageId());
        assertEquals(40002L, row.getReceiverUserId());
        assertFalse(row.getReadFlag());
        assertThrows(AccessDeniedException.class, () -> messages.delete(43001L));
        assertEquals(before, versions());
    }

    @Test
    void heartbeatSearchRequiresAdministrator() {
        db.update("""
                INSERT INTO t_heart_beat_record
                    (heart_beat_record_id,project_path,server_ip,process_no,process_start_time,heart_beat_time)
                VALUES (44001,'Fixture','192.0.2.1',1,'2025-01-01','2025-01-02 23:59:59'),
                       (44002,'Fixture','192.0.2.2',2,'2025-01-01','2025-01-03'),
                       (44003,'Other','192.0.2.3',3,'2025-01-01','2025-01-02')
                """);
        var before = versions();
        var heartbeat = bean(HeartbeatController.class);
        var query = page(new HeartbeatRecordQueryDTO());
        query.setStartDate(LocalDate.of(2025, 1, 2));
        query.setEndDate(query.getStartDate());
        query.setKeywords("fixture");
        login(40001, false, "*");
        assertThrows(AccessDeniedException.class, () -> heartbeat.query(query));
        login(40003, true);
        var result = heartbeat.query(query).getData();
        assertEquals(1L, result.getTotal());
        var row = result.getList().get(0);
        assertEquals(44001, row.getHeartBeatRecordId());
        assertEquals("192.0.2.1", row.getServerIp());
        assertEquals(before, versions());
    }

    private static <T extends PageQueryDTO> T page(T query) {
        query.setPageNum(1L);
        query.setPageSize(10L);
        query.setSearchCount(true);
        return query;
    }

    // Check row identities and versions without putting configuration values in assertion output.
    private List<String> versions() {
        return db.queryForList("""
                SELECT 'config:' || config_id || ':' || xmin::text FROM t_config
                UNION ALL SELECT 'dict:' || dict_id || ':' || xmin::text FROM t_dict
                UNION ALL SELECT 'item:' || dict_data_id || ':' || xmin::text FROM t_dict_data
                UNION ALL SELECT 'file:' || file_id || ':' || xmin::text FROM t_file
                UNION ALL SELECT 'message:' || message_id || ':' || xmin::text FROM t_message
                UNION ALL SELECT 'heartbeat:' || heart_beat_record_id || ':' || xmin::text FROM t_heart_beat_record
                ORDER BY 1
                """, String.class);
    }
}
