package wildliferescue.model;

import wildliferescue.enums.AnimalType;
import wildliferescue.exception.ErrorType;
import wildliferescue.exception.ValidationException;

/** Factory that creates the right Animal subclass for an animal type. */
public final class AnimalFactory {
    /** Largest number of animals accepted in one report (guards against typing mistakes such as 10000). */
    public static final int MAX_ANIMALS = 1000;

    private AnimalFactory() { }

    public static Animal create(String typeText, int count) throws ValidationException {
        AnimalType type = AnimalType.fromString(typeText);
        if (count < 1 || count > MAX_ANIMALS) {
            throw new ValidationException(ErrorType.INVALID_REPORT, "Number of animals must be between 1 and " + MAX_ANIMALS + " (got " + count + ").");
        }
        switch (type) {
            case BIRD:      return new Bird(count);
            case REPTILE:   return new Reptile(count);
            case MAMMAL:    return new Mammal(count);
            default:        return new OtherAnimal(count);
        }
    }
}
