package org.openats.modules.application.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.openats.modules.application.entity.PortalAccessEntity;

@Mapper
public interface GuestMapper {
    Long started(String request);
    int create(Long access, Long company, Long publication, String request, String credential, int days);
    PortalAccessEntity lock(String credential, String session);
    int rotate(Long access, String session, int minutes);
    int renew(Long access, int days);
    int expireAsset(Long access, String asset, int hours);
    int exit(Long access, boolean discard);
    String expires(Long access);
}
