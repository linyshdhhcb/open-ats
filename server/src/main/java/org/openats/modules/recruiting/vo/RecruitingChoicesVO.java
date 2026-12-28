package org.openats.modules.recruiting.vo;

import java.util.List;
import java.util.Map;

public record RecruitingChoicesVO(List<Person> people, Map<Long, String> departments, String companyName,
                                  List<String> grantableActions, List<String> grantableFields) {
    public record Person(Long id, String name, String department) {}
}
