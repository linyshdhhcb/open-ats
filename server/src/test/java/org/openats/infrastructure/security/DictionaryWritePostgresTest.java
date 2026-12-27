package org.openats.infrastructure.security;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.mybatis.spring.SqlSessionTemplate;
import org.openats.common.response.ApiResponse;
import org.openats.common.validation.ValidateList;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.system.dictionary.cache.DictionaryCache;
import org.openats.modules.system.dictionary.controller.DictionaryController;
import org.openats.modules.system.dictionary.dto.DictionaryCreateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryDataCreateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryDataUpdateDTO;
import org.openats.modules.system.dictionary.dto.DictionaryUpdateDTO;
import org.openats.modules.system.dictionary.mapper.DictionaryDataMapper;
import org.openats.modules.system.dictionary.mapper.DictionaryMapper;
import org.openats.modules.system.dictionary.service.DictionaryService;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DictionaryWritePostgresTest {
    @EnableMethodSecurity
    @EnableCaching
    static class Proxies {}

    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private IsolatedPostgres postgres;
    private JdbcTemplate db;
    private DictionaryController controller;

    @BeforeAll
    void setUp(@TempDir Path temp) throws Exception {
        postgres = new IsolatedPostgres(temp);
        var source = postgres.start();
        db = new JdbcTemplate(source);
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(source);
        factory.setMapperLocations(new ClassPathResource("mapper/system/dictionary/DictionaryMapper.xml"),
                new ClassPathResource("mapper/system/dictionary/DictionaryDataMapper.xml"));
        var session = new SqlSessionTemplate(factory.getObject());
        context.registerBean(DictionaryMapper.class, () -> session.getMapper(DictionaryMapper.class));
        context.registerBean(DictionaryDataMapper.class, () -> session.getMapper(DictionaryDataMapper.class));
        context.registerBean("permission", PermissionChecker.class);
        context.register(Proxies.class, ConcurrentMapCacheManager.class, DictionaryCache.class,
                DictionaryService.class, DictionaryController.class);
        context.refresh();
        controller = context.getBean(DictionaryController.class);
        db.update("""
                INSERT INTO t_dict (dict_id, dict_code, dict_name)
                VALUES (101,'A','A'), (102,'B','B'), (103,'C','C'), (104,'D','D'), (105,'E','E')
                """);
        db.update("""
                INSERT INTO t_dict_data (dict_data_id, dict_id, data_value, data_label, sort_order)
                VALUES (201,104,'a','a',1), (202,104,'b','b',2), (203,104,'c','c',3), (204,105,'a','a',1)
                """);
    }

    @AfterEach
    void clear() {
        StaffTestIdentity.clear();
    }

    @AfterAll
    void tearDown() throws Exception {
        try {
            context.close();
        } finally {
            if (postgres != null) postgres.close();
        }
    }

    @Test
    void dictionaryWritesAffectOnlySelectedRows() {
        var add = new DictionaryCreateDTO();
        add.setDictCode("F");
        add.setDictName("new");
        check("dict:add", () -> controller.add(add), "F");
        assertEquals("new", db.queryForObject("SELECT dict_name FROM t_dict WHERE dict_code='F'", String.class));
        var update = new DictionaryUpdateDTO();
        update.setDictId(101L);
        update.setDictCode("A");
        update.setDictName("updated");
        check("dict:update", () -> controller.update(update), "A");
        assertEquals("updated", db.queryForObject("SELECT dict_name FROM t_dict WHERE dict_id=101", String.class));
        check("dict:updateDisabled", () -> controller.updateDisabled(101L), "A");
        assertTrue(db.queryForObject("SELECT disabled_flag FROM t_dict WHERE dict_id=101", Boolean.class));
        check("dict:delete", () -> controller.delete(101L), "A");
        check("dict:delete", () -> controller.batchDelete(new ValidateList<>(List.of(102L, 103L))), "B", "C");
        assertEquals(List.of("D","E","F"), db.queryForList("SELECT dict_code FROM t_dict ORDER BY dict_code", String.class));
    }

    @Test
    void itemWritesAffectOnlySelectedRows() {
        var add = new DictionaryDataCreateDTO();
        add.setDictId(105L);
        add.setDataValue("b");
        add.setDataLabel("new");
        add.setSortOrder(2);
        check("dictData:add", () -> controller.addDictData(add), "105:b");
        assertEquals("new", db.queryForObject("SELECT data_label FROM t_dict_data WHERE dict_id=105 AND data_value='b'", String.class));
        var update = new DictionaryDataUpdateDTO();
        update.setDictId(104L);
        update.setDictCode("D");
        update.setDictDataId(201L);
        update.setDataValue("a");
        update.setDataLabel("updated");
        update.setSortOrder(1);
        check("dictData:update", () -> controller.updateDictData(update), "104:a");
        assertEquals("updated", db.queryForObject("SELECT data_label FROM t_dict_data WHERE dict_data_id=201", String.class));
        check("dictData:updateDisabled", () -> controller.updateDictDataDisabled(201L), "104:a");
        assertTrue(db.queryForObject("SELECT disabled_flag FROM t_dict_data WHERE dict_data_id=201", Boolean.class));
        check("dictData:delete", () -> controller.deleteDictData(201L), "104:a");
        check("dictData:delete", () -> controller.batchDeleteDictData(new ValidateList<>(List.of(202L, 203L))), "104:b", "104:c");
        assertEquals(0, db.queryForObject("SELECT count(*) FROM t_dict_data WHERE dict_id=104", Integer.class));
    }

    private void check(String action, Supplier<ApiResponse<String>> call, String... expectedChanges) {
        var before = snapshot();
        StaffTestIdentity.login(31, false, null, "support:dict:query", "support:dictData:query");
        assertThrows(AccessDeniedException.class, call::get);
        assertEquals(before, snapshot(), action);

        StaffTestIdentity.login(32, false, null, "support:" + action);
        assertTrue(call.get().getOk(), action);
        var after = snapshot();
        var changed = new HashSet<>(before.keySet());
        changed.addAll(after.keySet());
        changed.removeIf(key -> java.util.Objects.equals(before.get(key), after.get(key)));
        assertEquals(Set.of(expectedChanges), changed, action);
    }

    // Include the PostgreSQL row version so even same-value writes to unrelated objects fail.
    private Map<String, String> snapshot() {
        return db.query("""
                SELECT dict_code, xmin::text || row_to_json(d)::text FROM t_dict d
                UNION ALL
                SELECT dict_id || ':' || data_value, xmin::text || row_to_json(i)::text FROM t_dict_data i
                """, rows -> {
            var result = new HashMap<String, String>();
            while (rows.next()) assertNull(result.put(rows.getString(1), rows.getString(2)));
            return result;
        });
    }
}
