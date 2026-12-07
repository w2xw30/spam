package sahayog.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HelpRequestTest {

    @Test
    void factoryCreatesTheRightSubclass() {
        assertInstanceOf(RescueRequest.class, HelpRequest.fromNeed("rescue", 1));
        assertInstanceOf(MedicalRequest.class, HelpRequest.fromNeed("Medical", 1));
        assertInstanceOf(FoodRequest.class, HelpRequest.fromNeed(" food ", 1));
        assertInstanceOf(ShelterRequest.class, HelpRequest.fromNeed("shelter", 1));
        assertInstanceOf(GeneralRequest.class, HelpRequest.fromNeed("something else", 1));
    }

    @Test
    void rescueIsMoreImportantThanShelter() {
        HelpRequest rescue = new RescueRequest(2);
        HelpRequest shelter = new ShelterRequest(2);
        assertTrue(rescue.priorityScore() > shelter.priorityScore());
    }

    @Test
    void peopleCountIsAtLeastOne() {
        assertEquals(1, new MedicalRequest(0).getPeopleCount());
    }
}
