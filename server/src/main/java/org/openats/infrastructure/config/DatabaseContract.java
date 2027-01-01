package org.openats.infrastructure.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Cheap preflight before application jobs can obtain a connection. Full enforcement
 * fingerprints and installation-specific grants are verified by database/current.py.
 */
public final class DatabaseContract {
    private DatabaseContract() {}

    private static final String CHECK = """
            SELECT current_schema()='public'
               AND current_setting('server_version_num')::integer / 10000 = 16
               AND current_setting('server_encoding')='UTF8'
               AND (SELECT count(*)=1158 AND count(*) FILTER (WHERE is_identity='YES')=64
                      FROM information_schema.columns WHERE table_schema='public')
               AND (SELECT count(*)=97 AND bool_and(has_table_privilege(oid,'SELECT')
                              AND has_table_privilege(oid,'INSERT') AND has_table_privilege(oid,'UPDATE')
                              AND has_table_privilege(oid,'DELETE'))
                      FROM pg_class WHERE relnamespace='public'::regnamespace AND relkind='r')
               AND (SELECT bool_and(has_sequence_privilege(oid,'USAGE')) FROM pg_class
                      WHERE relnamespace='public'::regnamespace AND relkind='S')
               AND has_table_privilege('public.v_flow_node','SELECT')
               AND has_function_privilege('public.openats_transfer_allowed()', 'EXECUTE')
               AND to_regclass('public.t_form_revision') IS NOT NULL
               AND to_regclass('public.t_flow_migration_item') IS NOT NULL
               AND to_regclass('public.t_privacy_request') IS NOT NULL
               AND to_regclass('public.t_retention_rule') IS NOT NULL
               AND to_regclass('public.t_guest_access') IS NOT NULL
               AND to_regclass('public.t_transfer_batch') IS NOT NULL
               AND EXISTS (SELECT FROM public.t_recovery_change WHERE position=0 AND operation='HEAD')
               AND EXISTS (SELECT FROM pg_index WHERE indexrelid='public.uq_current_visit'::regclass
                           AND indisunique AND indisvalid AND indisready)
               AND (SELECT count(*) FILTER (WHERE tgname='recovery_fact')=33
                          AND count(*) FILTER (WHERE tgname IN
                              ('check_application_visit','check_visit_application','trg_purpose_anchor'))=3
                          AND bool_and(tgenabled IN ('O','A'))
                      FROM pg_trigger JOIN pg_class ON pg_class.oid=tgrelid
                     WHERE relnamespace='public'::regnamespace)
            """;

    public static void verify(Connection connection) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.setQueryTimeout(15);
            try (var result = statement.executeQuery(CHECK)) {
                if (!result.next() || !result.getBoolean(1)) {
                    throw new SQLException("OpenATS requires active PostgreSQL schema 058 and application grants");
                }
            }
        }
    }
}
