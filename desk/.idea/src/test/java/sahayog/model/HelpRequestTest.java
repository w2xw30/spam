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
    void resourcesGrowWithPeople() {
        HelpRequest food = new FoodRequest(10);
        assertEquals(20, food.requiredResources().get(0).getQuantity());   // 2 kg rice each
        HelpRequest shelter = new ShelterRequest(12);
        assertEquals(3, shelter.requiredResources().get(0).getQuantity()); // 1 tarpaulin per 5 people
    }

    @Test
    void peopleCountIsAtLeastOne() {
        assertEquals(1, new MedicalRequest(0).getPeopleCount());
    }
}
