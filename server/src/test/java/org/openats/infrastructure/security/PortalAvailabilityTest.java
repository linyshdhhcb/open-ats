package org.openats.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.openats.modules.application.config.PortalAvailability;
import org.openats.modules.application.mapper.ContactReviewMapper;
import org.openats.modules.application.mapper.PortalMapper;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.HandlerMapping;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PortalAvailabilityTest {
    @Test
    void disablingSelfServiceDoesNotDisableGuestReceiptOrEmployeeLogin() throws Exception {
        var portals=mock(PortalMapper.class);
        var control=new PortalAvailability(portals,mock(ContactReviewMapper.class));
        var request=new MockHttpServletRequest();
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,"/portal/profile");
        assertTrue(control.preHandle(request,new MockHttpServletResponse(),this));
        ReflectionTestUtils.setField(control,"enabled",false);
        control.run(null);
        verify(portals).clearProofs(true);
        verify(portals).clearAccountProofs(true);
        verify(portals).stopInvitations();
        for (String route : java.util.List.of("profile","change","book","withdraw/{version}","account/open","joining","respond","recover","save")) {
            request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,"/portal/"+route);
            var response=new MockHttpServletResponse();
            assertFalse(control.preHandle(request,response,this));
            assertTrue(response.getContentAsString().contains("30001"));
        }
        for (String path : java.util.List.of("/portal/logout","/portal/account/site","/portal/guest/receipt")) {
            request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,path);
            assertTrue(control.preHandle(request,new MockHttpServletResponse(),this));
        }
        request.addHeader("X-Portal-Session","g.test");
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,"/portal/save");
        assertTrue(control.preHandle(request,new MockHttpServletResponse(),this));
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,"/portal/profile");
        assertFalse(control.preHandle(request,new MockHttpServletResponse(),this));
    }
}
