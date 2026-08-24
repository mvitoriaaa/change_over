package com.foxconn.smtchangeover.userRegistration;

import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserRegistrationDTOTest {

    private void assertMatch(Object o1, Object o2) {
        assertEquals(o1, o2);
        assertEquals(o1.hashCode(), o2.hashCode());
        assertNotNull(o1.toString());
        assertNotNull(o2.toString());
    }

    @Test
    void testBase_ExhaustiveBranches() {
        UserRegistrationDTO.Base b1 = createFullBase();
        UserRegistrationDTO.Base b2 = createFullBase();

        // 1. Identity & Type
        assertMatch(b1, b1);
        assertNotEquals(null, b1);
        assertNotEquals(new Object(), b1);

        // 2. Field: Position
        b2.setPosition(null);
        assertNotEquals(b1, b2);
        b1.setPosition(null);
        assertMatch(b1, b2); // covers hashCode null branch for position
        b1.setPosition(1); b2.setPosition(1);

        // 3. Field: Responsibility
        b2.setResponsibility(null);
        assertNotEquals(b1, b2);
        b1.setResponsibility(null);
        assertMatch(b1, b2); // covers hashCode null branch for responsibility
    }

    @Test
    void testRequest_InheritanceBranches() {
        var r1 = UserRegistrationDTO.Request.builder().registrationNumber("user001").position(1).responsibility(UserResponsibility.APPROVE).build();
        var r2 = UserRegistrationDTO.Request.builder().registrationNumber("user001").position(1).responsibility(UserResponsibility.APPROVE).build();

        assertMatch(r1, r2);

        // Test Child Field Nullability in HashCode
        r2.setRegistrationNumber(null);
        assertNotEquals(r1, r2);

        r1.setRegistrationNumber(null);
        assertMatch(r1, r2); // covers hashCode null branch for registrationNumber

        // Test Parent Field difference
        r2.setPosition(2);
        assertNotEquals(r1, r2);
    }

    @Test
    void testResponse_ComplexBranches() {
        UserDTO.Resume u1 = UserDTO.Resume.builder().registrationNumber("user1").fullName("User One").build();
        UserDTO.Resume u2 = UserDTO.Resume.builder().registrationNumber("user2").fullName("User Two").build();

        var res1 = UserRegistrationDTO.Response.builder().id(1L).user(u1).build();
        var res2 = UserRegistrationDTO.Response.builder().id(1L).user(u1).build();

        assertMatch(res1, res2);

        // Test ID Null Branch
        res2.setId(null);
        assertNotEquals(res1, res2);
        res1.setId(null);
        assertMatch(res1, res2); // covers hashCode id null
        res1.setId(1L); res2.setId(1L);

        // Test User Null Branch
        res2.setUser(null);
        assertNotEquals(res1, res2);
        res1.setUser(null);
        assertMatch(res1, res2); // covers hashCode user null

        // Test User Content Diff
        res1.setUser(u1); res2.setUser(u2);
        assertNotEquals(res1, res2);
    }

    @Test
    void testUpdate_DeepInheritanceBranches() {
        var u1 = UserRegistrationDTO.Update.builder().id(5L).registrationNumber("user010").position(1).responsibility(UserResponsibility.APPROVE).build();
        var u2 = UserRegistrationDTO.Update.builder().id(5L).registrationNumber("user010").position(1).responsibility(UserResponsibility.APPROVE).build();

        assertMatch(u1, u2);

        // 1. Update Specific Field
        u2.setId(null);
        assertNotEquals(u1, u2);
        u1.setId(null);
        assertMatch(u1, u2); // covers hashCode id null
        u1.setId(5L); u2.setId(5L);

        // 2. Request Inherited Field
        u2.setRegistrationNumber(null);
        assertNotEquals(u1, u2);
        u1.setRegistrationNumber(null);
        assertMatch(u1, u2); // covers hashCode registrationNumber null
        u1.setRegistrationNumber("user010"); u2.setRegistrationNumber("user010");

        // 3. Base Inherited Field
        u2.setPosition(null);
        assertNotEquals(u1, u2);
        u1.setPosition(null);
        assertMatch(u1, u2); // covers hashCode position null
    }

    @Test
    void testInfrastructureAndBuilders() {
        // Outer class instantiation
        assertInstanceOf(UserRegistrationDTO.class, new UserRegistrationDTO());

        // Builders ToString coverage
        assertNotNull(UserRegistrationDTO.Base.builder().toString());
        assertNotNull(UserRegistrationDTO.Request.builder().toString());
        assertNotNull(UserRegistrationDTO.Response.builder().toString());
        assertNotNull(UserRegistrationDTO.Update.builder().toString());

        // CanEqual Check (Polymorphism)
        var base = new UserRegistrationDTO.Base();
        var req = new UserRegistrationDTO.Request();
        assertNotEquals(base, req); // Forces canEqual check to return false
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        UserRegistrationDTO.Base base = new UserRegistrationDTO.Base();
        base.setPosition(1);
        assertEquals(1, base.getPosition());

        UserRegistrationDTO.Request req = new UserRegistrationDTO.Request();
        req.setRegistrationNumber("user001");
        assertEquals("user001", req.getRegistrationNumber());

        UserRegistrationDTO.Response res = new UserRegistrationDTO.Response();
        res.setId(1L);
        assertEquals(1L, res.getId());

        UserRegistrationDTO.Update up = new UserRegistrationDTO.Update();
        up.setId(1L);
        assertEquals(1L, up.getId());
    }

    private UserRegistrationDTO.Base createFullBase() {
        return UserRegistrationDTO.Base.builder()
                .position(1)
                .responsibility(UserResponsibility.APPROVE)
                .build();
    }

    @Test
    void testBase_WithAllResponsibilityEnums() {
        UserRegistrationDTO.Base base1 = UserRegistrationDTO.Base.builder()
                .responsibility(UserResponsibility.APPROVE)
                .build();
        UserRegistrationDTO.Base base2 = UserRegistrationDTO.Base.builder()
                .responsibility(UserResponsibility.OBSERVER)
                .build();

        assertNotEquals(base1, base2);
        assertEquals(UserResponsibility.APPROVE, base1.getResponsibility());
        assertEquals(UserResponsibility.OBSERVER, base2.getResponsibility());
    }

    @Test
    void testResponse_WithUserSet() {
        UserDTO.Resume user1 = UserDTO.Resume.builder().registrationNumber("user1").fullName("User 1").build();
        UserDTO.Resume user2 = UserDTO.Resume.builder().registrationNumber("user1").fullName("User 1").build();

        var res1 = UserRegistrationDTO.Response.builder().user(user1).build();
        var res2 = UserRegistrationDTO.Response.builder().user(user2).build();

        assertMatch(res1, res2);
    }

    @Test
    void testUpdate_WithZeroValues() {
        var u1 = UserRegistrationDTO.Update.builder().id(0L).position(0).build();
        var u2 = UserRegistrationDTO.Update.builder().id(0L).position(0).build();

        assertMatch(u1, u2);
    }

    @Test
    void testRequest_WithNullRegistrationNumber() {
        var r1 = UserRegistrationDTO.Request.builder()
                .registrationNumber(null)
                .position(1)
                .responsibility(UserResponsibility.APPROVE)
                .build();
        var r2 = UserRegistrationDTO.Request.builder()
                .registrationNumber(null)
                .position(1)
                .responsibility(UserResponsibility.APPROVE)
                .build();

        assertMatch(r1, r2);
    }

    @Test
    void testBase_PositionNullVsValue() {
        UserRegistrationDTO.Base b1 = UserRegistrationDTO.Base.builder().position(null).build();
        UserRegistrationDTO.Base b2 = UserRegistrationDTO.Base.builder().position(1).build();

        assertNotEquals(b1, b2);

        b1.setPosition(1);
        assertMatch(b1, b2);
    }

    @Test
    void testUpdate_AllFieldsNull() {
        var u1 = new UserRegistrationDTO.Update();
        var u2 = new UserRegistrationDTO.Update();

        assertMatch(u1, u2);
    }

    @Test
    void testResponse_LongIdValues() {
        var r1 = UserRegistrationDTO.Response.builder().id(Long.MAX_VALUE).build();
        var r2 = UserRegistrationDTO.Response.builder().id(Long.MAX_VALUE).build();

        assertMatch(r1, r2);
    }

    @Test
    void testRequest_RegistrationNumberValues() {
        var r1 = UserRegistrationDTO.Request.builder().registrationNumber("user999").build();
        var r2 = UserRegistrationDTO.Request.builder().registrationNumber("user999").build();

        assertMatch(r1, r2);
    }
}
