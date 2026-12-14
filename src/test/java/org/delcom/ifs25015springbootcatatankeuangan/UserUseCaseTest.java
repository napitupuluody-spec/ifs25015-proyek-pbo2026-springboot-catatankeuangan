package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.UserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.PasswordHasher;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Role;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.UserUseCase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserUseCaseTest {

    @Test
    void listsGetsAndUpdatesProfileAndPhoto() throws Exception {
        UserRepository repo = new UserRepository();
        User u2 = repo.create("user2", PasswordHasher.hash("1234"), "User Dua", Role.USER);
        UserUseCase useCase = new UserUseCase(repo);

        assertEquals(1, useCase.listUsers().size());
        assertEquals("User Dua", useCase.getUser(u2.getId()).getFullName());

        assertThrows(ValidationException.class, () -> useCase.getUser(0));
        assertThrows(EntityNotFoundException.class, () -> useCase.getUser(999));

        User renamedOnly = useCase.updateProfile(u2.getId(), "User Dua Baru", null);
        assertEquals("User Dua Baru", renamedOnly.getFullName());
        assertTrue(PasswordHasher.matches("1234", renamedOnly.getPasswordHash()));

        User renamedBlankPass = useCase.updateProfile(u2.getId(), "User Dua Lagi", "   ");
        assertTrue(PasswordHasher.matches("1234", renamedBlankPass.getPasswordHash()));

        User updatedPass = useCase.updateProfile(u2.getId(), "User Final", "newpass12");
        assertTrue(PasswordHasher.matches("newpass12", updatedPass.getPasswordHash()));

        assertThrows(ValidationException.class, () -> useCase.updateProfile(u2.getId(), null, null));
        assertThrows(ValidationException.class, () -> useCase.updateProfile(u2.getId(), "   ", null));
        assertThrows(ValidationException.class, () -> useCase.updateProfile(u2.getId(), "Valid", "12"));
        assertThrows(ValidationException.class, () -> useCase.updateProfile(u2.getId(), "Valid", "1234567"));

        User withPhoto = useCase.updatePhoto(u2.getId(), "/uploads/avatar.png");
        assertEquals("/uploads/avatar.png", withPhoto.getPhotoPath());
        assertThrows(ValidationException.class, () -> useCase.updatePhoto(u2.getId(), null));
        assertThrows(ValidationException.class, () -> useCase.updatePhoto(u2.getId(), "   "));
    }
}
