package com.foxconn.smtchangeover.flow;

import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FlowDTOTest {

    /**
     * Used to check equality between objects, calls hashCode() and toString() to cover generated code
     */
    private void assertMatch(Object o1, Object o2) {
        assertEquals(o1, o2);
        assertEquals(o1.hashCode(), o2.hashCode());
        assertNotNull(o1.toString());
        assertNotNull(o2.toString());
    }

    /**
     * Used to check inequality between objects
     */
    private void assertNoMatch(Object o1, Object o2) {
        assertNotEquals(o1, o2);
    }

    // ==================================================================================
    // 1. CLASS: BASE (5 Fields: title, sequential, useTo, enabled, createdBy)
    // ==================================================================================
    @Test
    void testBase_Matrix() {
        // Setup object
        FlowDTO.Base b1 = FlowDTO.Base.builder()
                .title("T").sequential(true).useTo(UseToEnum.FAI).enabled(true).build();
        FlowDTO.Base b2 = FlowDTO.Base.builder()
                .title("T").sequential(true).useTo(UseToEnum.FAI).enabled(true).build();

        // 1. Identity & Basic Checks
        assertMatch(b1, b1);
        assertNoMatch(b1, null);
        assertNoMatch(b1, new Object());

        // 2. Field: Title
        b2.setTitle(null);
        assertNoMatch(b1, b2);
        b1.setTitle(null);
        assertMatch(b1, b2); // Cover HashCode null branch
        b1.setTitle("X");
        b2.setTitle("Y");
        assertNoMatch(b1, b2);
        b1.setTitle("T");
        b2.setTitle("T"); // Reset

        // 3. Field: Sequential (Boolean Tri-State)
        b2.setSequential(false);
        assertNoMatch(b1, b2); // True vs False
        b2.setSequential(null);
        assertNoMatch(b1, b2); // Value vs Null
        b1.setSequential(null);
        assertMatch(b1, b2);   // Null vs Null
        b1.setSequential(true);
        b2.setSequential(true); // Reset

        // 4. Field: UseTo (Enum)
        b2.setUseTo(UseToEnum.CHECKLIST);
        assertNoMatch(b1, b2);
        b2.setUseTo(null);
        assertNoMatch(b1, b2);
        b1.setUseTo(null);
        assertMatch(b1, b2);
        b1.setUseTo(UseToEnum.FAI);
        b2.setUseTo(UseToEnum.FAI); // Reset

        // 5. Field: Enabled (Boolean Tri-State)
        b2.setEnabled(false);
        assertNoMatch(b1, b2); // True vs False
        b2.setEnabled(null);
        assertNoMatch(b1, b2); // Value vs Null
        b1.setEnabled(null);
        assertMatch(b1, b2);   // Null vs Null
        b1.setEnabled(true);
        b2.setEnabled(true); // Reset

        // 6. Field: CreatedBy        assertNoMatch(b1, b2);        assertMatch(b1, b2);
    }

    // ==================================================================================
    // 2. CLASS: RESPONSE (Extends Base, Adds ID + createdAt)
    // ==================================================================================
    @Test
    void testResponse_Matrix() {
        LocalDateTime now = LocalDateTime.now();
        FlowDTO.Response r1 = FlowDTO.Response.builder()
                .id(1L).title("A").createdAt(now).build();
        FlowDTO.Response r2 = FlowDTO.Response.builder()
                .id(1L).title("A").createdAt(now).build();

        assertMatch(r1, r2);

        // 1. Field: ID
        r2.setId(2L);
        assertNoMatch(r1, r2);
        r2.setId(null);
        assertNoMatch(r1, r2);
        r1.setId(null);
        assertMatch(r1, r2); // Cover HashCode null branch
        r1.setId(1L);
        r2.setId(1L);

        // 2. Field: CreatedAt
        r2.setCreatedAt(now.plusMinutes(1));
        assertNoMatch(r1, r2);
        r2.setCreatedAt(null);
        assertNoMatch(r1, r2);
        r1.setCreatedAt(null);
        assertMatch(r1, r2); // Cover HashCode null branch
        r1.setCreatedAt(now);
        r2.setCreatedAt(now);

        // 3. Inherited Field (Title)  
        r2.setTitle("B");
        assertNoMatch(r1, r2);
    }

    @Test
    void testRequest_Matrix() {
        FlowCreateWithItemsRequestDTO r1 = FlowCreateWithItemsRequestDTO.builder().title("A").build();
        FlowCreateWithItemsRequestDTO r2 = FlowCreateWithItemsRequestDTO.builder().title("A").build();

        assertMatch(r1, r2);

        // Inherited Only
        r2.setTitle("B");
        assertNoMatch(r1, r2);
    }

    // ==================================================================================
    // 4. CLASS: REQUEST WITH ITEMS (Extends Request, Adds registration List)
    // ==================================================================================
    @Test
    void testRequestWithItems_Matrix() {
        List<UserRegistrationDTO.Request> listA = Collections.singletonList(
                UserRegistrationDTO.Request.builder().registrationNumber("user001").build());
        List<UserRegistrationDTO.Request> listB = Collections.singletonList(
                UserRegistrationDTO.Request.builder().registrationNumber("user002").build());

        var r1 = FlowCreateWithItemsRequestDTO.builder().title("T").registration(listA).build();
        var r2 = FlowCreateWithItemsRequestDTO.builder().title("T").registration(listA).build();

        assertMatch(r1, r2);

        // 1. Field: List Content 
        r2.setRegistration(listB);
        assertNoMatch(r1, r2);

        // 2. Field: List Nullability
        r2.setRegistration(null);
        assertNoMatch(r1, r2);
        r1.setRegistration(null);
        assertMatch(r1, r2); // Cover HashCode null branch

        // 3. Field: List Empty vs Null
        r1.setRegistration(Collections.emptyList());
        // r2 is null
        assertNoMatch(r1, r2);

        // 4. Inherited
        r1.setRegistration(null);
        r2.setRegistration(null);
        r2.setTitle("Diff");
        assertNoMatch(r1, r2);
    }

    // ==================================================================================
    // 5. CLASS: RESPONSE WITH DEPARTMENTS (Extends Response, Adds departments List)
    // ==================================================================================
    @Test
    void testResponseWithDepartments_Matrix() {
        var r1 = FlowWithDepartmentsAndItemsResponseDTO.builder()
                .id(1L).title("T").departments(Collections.emptyList()).build();
        var r2 = FlowWithDepartmentsAndItemsResponseDTO.builder()
                .id(1L).title("T").departments(Collections.emptyList()).build();

        assertMatch(r1, r2);

        // 1. Field: departments List
        r2.setDepartments(null);
        assertNoMatch(r1, r2);
        r1.setDepartments(null);
        assertMatch(r1, r2); // Cover HashCode null

        // 2. Inherited fields
        r2.setId(2L);
        assertNoMatch(r1, r2);
    }

    // ==================================================================================
    // 6. CLASS: RESPONSE WITH ITEMS (Extends Response, Adds registration List)
    // ==================================================================================
    @Test
    void testResponseWithItems_Matrix() {
        var r1 = FlowDTO.ResponseWithItems.builder()
                .id(1L).title("T").registration(null).build();
        var r2 = FlowDTO.ResponseWithItems.builder()
                .id(1L).title("T").registration(null).build();

        assertMatch(r1, r2);

        // 1. Field: registration List
        r1.setRegistration(Collections.emptyList());
        r2.setRegistration(null);
        assertNoMatch(r1, r2);
        r1.setRegistration(null);
        assertMatch(r1, r2);

        // 2. Inherited fields
        r2.setId(2L);
        assertNoMatch(r1, r2);
        r2.setId(1L);
        r2.setTitle("Diff");
        assertNoMatch(r1, r2);
    }

    // ==================================================================================
    // 7. CLASS: UPDATE WITH ITEMS (Extends Base, Adds id, enabled, registration)
    // ==================================================================================
    @Test
    void testUpdateWithItems_Matrix() {
        List<UserRegistrationDTO.Update> listA = Collections.emptyList();

        var u1 = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L).enabled(true).registration(listA).build();
        var u2 = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L).enabled(true).registration(listA).build();

        assertMatch(u1, u2);

        // 1. Field: ID
        u2.setId(99L);
        assertNoMatch(u1, u2);
        u2.setId(null);
        assertNoMatch(u1, u2);
        u1.setId(null);
        assertMatch(u1, u2); // Cover HashCode null
        u1.setId(1L);
        u2.setId(1L);

        // 2. Field: enabled (This class has its own enabled field)
        u2.setEnabled(false);
        assertNoMatch(u1, u2);
        u2.setEnabled(null);
        assertNoMatch(u1, u2);
        u1.setEnabled(null);
        assertMatch(u1, u2);
        u1.setEnabled(true);
        u2.setEnabled(true);

        // 3. Field: registration List
        u2.setRegistration(null);
        assertNoMatch(u1, u2);
        u1.setRegistration(null);
        assertMatch(u1, u2); // Cover HashCode null

        // 4. Inherited (Base) - title from Base class
        u2.setTitle("Changed");
        assertNoMatch(u1, u2);
    }

    // ==================================================================================
    // 8. TECHNICAL & INFRASTRUCTURE COVERAGE
    // ==================================================================================
    @Test
    void testCanEqual_Polymorphism() {
        // Test canEqual protection between siblings and cousins in hierarchy
        FlowDTO.Base base = new FlowDTO.Base();
        FlowDTO.Response resp = new FlowDTO.Response();
        FlowDTO.ResponseWithItems respItems = new FlowDTO.ResponseWithItems();
        FlowWithDepartmentsAndItemsResponseDTO respDepts = new FlowWithDepartmentsAndItemsResponseDTO();
        FlowCreateWithItemsRequestDTO reqItems = new FlowCreateWithItemsRequestDTO();
        FlowUpdateWithItemsRequestDTO update = new FlowUpdateWithItemsRequestDTO();

        assertNoMatch(base, reqItems);
        assertNoMatch(reqItems, resp);
        assertNoMatch(resp, respItems);
        assertNoMatch(respItems, respDepts);
        assertNoMatch(reqItems, update);
        assertNoMatch(respItems, reqItems);
    }

    @Test
    void testInfrastructure() {
        // 1. Outer Class Instantiation
        assertInstanceOf(FlowDTO.class, new FlowDTO());

        // 2. All Builders ToString
        assertNotNull(FlowDTO.Base.builder().toString());
        assertNotNull(FlowDTO.Response.builder().toString());
        assertNotNull(FlowDTO.ResponseWithItems.builder().toString());
        assertNotNull(FlowWithDepartmentsAndItemsResponseDTO.builder().toString());
        assertNotNull(FlowCreateWithItemsRequestDTO.builder().toString());
        assertNotNull(FlowUpdateWithItemsRequestDTO.builder().toString());

        // 3. All No-Args Constructors (Explicit Call)
        assertNotNull(new FlowDTO.Base());
        assertNotNull(new FlowDTO.Response());
        assertNotNull(new FlowDTO.ResponseWithItems());
        assertNotNull(new FlowWithDepartmentsAndItemsResponseDTO());
        assertNotNull(new FlowCreateWithItemsRequestDTO());
        assertNotNull(new FlowUpdateWithItemsRequestDTO());
    }

    @Test
    void testBase_WithAllUseToEnums() {
        FlowDTO.Base b1 = FlowDTO.Base.builder().useTo(UseToEnum.FAI).build();
        FlowDTO.Base b2 = FlowDTO.Base.builder().useTo(UseToEnum.CHECKLIST).build();
        FlowDTO.Base b3 = FlowDTO.Base.builder().useTo(UseToEnum.CHANGE_OVER_REPORT).build();

        assertNoMatch(b1, b2);
        assertNoMatch(b2, b3);
        assertNoMatch(b1, b3);
    }

    @Test
    void testResponse_WithCreatedAtTimestamps() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime past = now.minusDays(1);

        FlowDTO.Response r1 = FlowDTO.Response.builder()
                .id(1L).createdAt(now).build();
        FlowDTO.Response r2 = FlowDTO.Response.builder()
                .id(1L).createdAt(past).build();

        assertNoMatch(r1, r2);
    }

    @Test
    void testRequestWithItems_EmptyVsNullList() {
        var r1 = FlowCreateWithItemsRequestDTO.builder()
                .registration(Collections.emptyList())
                .build();
        var r2 = FlowCreateWithItemsRequestDTO.builder()
                .registration(null)
                .build();

        assertNoMatch(r1, r2);
    }

    @Test
    void testUpdateWithItems_WithLongIdValues() {
        var u1 = FlowUpdateWithItemsRequestDTO.builder().id(Long.MAX_VALUE).build();
        var u2 = FlowUpdateWithItemsRequestDTO.builder().id(Long.MAX_VALUE).build();

        assertMatch(u1, u2);
    }

    @Test
    void testBase_SequentialBooleanValues() {
        FlowDTO.Base trueSeq = FlowDTO.Base.builder().sequential(true).build();
        FlowDTO.Base falseSeq = FlowDTO.Base.builder().sequential(false).build();

        assertNoMatch(trueSeq, falseSeq);
    }

    @Test
    void testBase_EnabledBooleanValues() {
        FlowDTO.Base trueEnabled = FlowDTO.Base.builder().enabled(true).build();
        FlowDTO.Base falseEnabled = FlowDTO.Base.builder().enabled(false).build();

        assertNoMatch(trueEnabled, falseEnabled);
    }

    @Test
    void testResponseWithDepartments_EmptyList() {
        var r1 = FlowWithDepartmentsAndItemsResponseDTO.builder()
                .id(1L)
                .departments(Collections.emptyList())
                .build();
        var r2 = FlowWithDepartmentsAndItemsResponseDTO.builder()
                .id(1L)
                .departments(Collections.emptyList())
                .build();

        assertMatch(r1, r2);
    }

    @Test
    void testBase_WithEmptyStrings() {
        FlowDTO.Base b1 = FlowDTO.Base.builder()
                .title("")
                .build();
        FlowDTO.Base b2 = FlowDTO.Base.builder()
                .title("")
                .build();

        assertMatch(b1, b2);
    }

    @Test
    void testResponse_WithZeroId() {
        FlowDTO.Response r1 = FlowDTO.Response.builder().id(0L).build();
        FlowDTO.Response r2 = FlowDTO.Response.builder().id(0L).build();

        assertMatch(r1, r2);
    }
}