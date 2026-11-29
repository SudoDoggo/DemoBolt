package com.example.courseprifs.fxControllers;

import com.example.courseprifs.model.*;
import javafx.scene.control.Alert;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 4 vieta: administratoriaus pokalbių funkcijos (MainForm 895–929 eil.).
 * 1 darbo kodo peržiūros 4 pastaba: metodai netikrina, ar kas nors pasirinkta, o deleteChat()
 * netikrina, ar getFoodOrderByChatId() negrąžino null – kyla NullPointerException.
 */
@DisplayName("Administratoriaus pokalbių funkcijos")
class ChatFunctionsTest extends MainFormTestBase {

    private final BasicUser buyer = client(20);
    private Chat chat;
    private Review message;

    private void selectChat() {
        chat = new Chat("Chat no Order7", null);
        chat.setId(3);
        form.allChats.getItems().setAll(chat);
        form.allChats.getSelectionModel().select(chat);
    }

    private void selectMessage() {
        message = new Review("Labas", buyer, chat);
        message.setId(40);
        form.chatMessages.getItems().setAll(message);
        form.chatMessages.getSelectionModel().select(message);
    }

    /** Charakterizaciniai testai: esama elgsena, kai elementai pasirinkti. Turi praeiti ir prieš, ir po pertvarkymo. */
    @Nested
    @DisplayName("Kai pokalbis / žinutė pasirinkti (esama elgsena)")
    class WithSelection {

        @Test
        @DisplayName("loadChatMessages(): įkeliamos pasirinkto pokalbio žinutės")
        void loadChatMessages() throws Exception {
            loginAs(admin());
            selectChat();
            Review r = new Review("Sveiki", buyer, chat);
            when(db.getReviewsByChatId(3)).thenReturn(List.of(r));

            form.loadChatMessages();

            assertEquals(List.of(r), form.chatMessages.getItems());
        }

        @Test
        @DisplayName("deleteChat(): atsiejamas nuo užsakymo, ištrinamas, sąrašai perkraunami")
        void deleteChat() throws Exception {
            loginAs(admin());
            selectChat();
            selectMessage();
            FoodOrder order = new FoodOrder("Order7", 5.0, buyer, restaurant(5, 0));
            order.setChat(chat);
            when(db.getFoodOrderByChatId(3)).thenReturn(order);
            Chat other = new Chat("Kitas", null);
            when(db.getAllRecords(Chat.class)).thenReturn(List.of(other));

            form.deleteChat();

            assertNull(order.getChat());
            verify(db).update(order);
            verify(db).delete(Chat.class, 3);
            assertEquals(List.of(other), form.allChats.getItems());
            assertTrue(form.chatMessages.getItems().isEmpty());
        }

        @Test
        @DisplayName("loadMessageInText(): žinutės tekstas perkeliamas į redagavimo lauką")
        void loadMessageInText() throws Exception {
            loginAs(admin());
            selectChat();
            selectMessage();
            form.messageText.setText("senas");

            form.loadMessageInText();

            assertEquals("Labas", form.messageText.getText());
        }

        @Test
        @DisplayName("deleteMessage(): žinutė ištrinama ir žinutės perkraunamos")
        void deleteMessage() throws Exception {
            loginAs(admin());
            selectChat();
            selectMessage();

            form.deleteMessage();

            verify(db).delete(Review.class, 40);
            verify(db).getReviewsByChatId(3);
        }

        @Test
        @DisplayName("updateMessage(): žinutės tekstas atnaujinamas iš lauko")
        void updateMessage() throws Exception {
            loginAs(admin());
            selectChat();
            selectMessage();
            form.messageText.setText("Pataisyta");

            form.updateMessage();

            assertEquals("Pataisyta", message.getReviewText());
            verify(db).update(message);
            verify(db).getReviewsByChatId(3);
        }

        @Test
        @DisplayName("createMessage(): sukuriama žinutė užsakymo pirkėjui")
        void createMessage() throws Exception {
            User admin = admin();
            loginAs(admin);
            selectChat();
            FoodOrder order = new FoodOrder("Order7", 5.0, buyer, restaurant(5, 0));
            when(db.getFoodOrderByChatId(3)).thenReturn(order);
            form.messageText.setText("Jūsų užsakymas vėluoja");

            form.createMessage(null);

            ArgumentCaptor<Review> captor = ArgumentCaptor.forClass(Review.class);
            verify(db).create(captor.capture());
            Review created = captor.getValue();
            assertEquals("Jūsų užsakymas vėluoja", created.getReviewText());
            assertEquals(LocalDate.now(), created.getDateCreated());
            assertSame(admin, created.getCommentOwner());
            assertSame(buyer, created.getFeedbackUser());
            assertSame(chat, created.getChat());
            verify(db).getReviewsByChatId(3);
        }
    }

    /**
     * TDD testai klaidos pataisymui (1 darbo peržiūros 4 pastaba).
     * PRIEŠ pataisymą jie NEPRAEINA (NullPointerException) – tai tyčia: įrodo, kad klaida egzistuoja.
     * Po pertvarkymo turi praeiti.
     */
    @Nested
    @DisplayName("Kai niekas nepasirinkta (klaidos pataisymas – TDD)")
    class WithoutSelection {

        @Test
        @DisplayName("loadChatMessages() be pokalbio: nelūžta, žinučių sąrašas išvalomas, DB nekviečiama")
        void loadChatMessages_noChat() throws Exception {
            loginAs(admin());
            form.chatMessages.getItems().add(new Review("x", buyer, null));

            assertDoesNotThrow(() -> form.loadChatMessages());

            assertTrue(form.chatMessages.getItems().isEmpty());
            verifyNoInteractions(db);
        }

        @Test
        @DisplayName("deleteChat() be pokalbio: įspėjimas, niekas netrinama")
        void deleteChat_noChat() throws Exception {
            loginAs(admin());

            assertDoesNotThrow(() -> form.deleteChat());

            verifyAlert(Alert.AlertType.WARNING, "Selection Required", "No chat selected");
            verifyNoInteractions(db);
        }

        @Test
        @DisplayName("deleteChat(), kai pokalbis nesusietas su užsakymu: pokalbis vis tiek ištrinamas")
        void deleteChat_noLinkedOrder() throws Exception {
            loginAs(admin());
            selectChat();
            when(db.getFoodOrderByChatId(3)).thenReturn(null);

            assertDoesNotThrow(() -> form.deleteChat());

            verify(db, never()).update(any());
            verify(db).delete(Chat.class, 3);
        }

        @Test
        @DisplayName("loadMessageInText() be žinutės: nelūžta, laukas išvalomas")
        void loadMessageInText_noMessage() throws Exception {
            loginAs(admin());
            form.messageText.setText("senas");

            assertDoesNotThrow(() -> form.loadMessageInText());

            assertEquals("", form.messageText.getText());
        }

        @Test
        @DisplayName("deleteMessage() be žinutės: įspėjimas, niekas netrinama")
        void deleteMessage_noMessage() throws Exception {
            loginAs(admin());
            selectChat();

            assertDoesNotThrow(() -> form.deleteMessage());

            verifyAlert(Alert.AlertType.WARNING, "Selection Required", "No message selected");
            verify(db, never()).delete(any(), anyInt());
        }

        @Test
        @DisplayName("updateMessage() be žinutės: įspėjimas, niekas neatnaujinama")
        void updateMessage_noMessage() throws Exception {
            loginAs(admin());
            selectChat();

            assertDoesNotThrow(() -> form.updateMessage());

            verifyAlert(Alert.AlertType.WARNING, "Selection Required", "No message selected");
            verify(db, never()).update(any());
        }

        @Test
        @DisplayName("createMessage() be pokalbio: įspėjimas, žinutė nekuriama")
        void createMessage_noChat() throws Exception {
            loginAs(admin());
            form.messageText.setText("Labas");

            assertDoesNotThrow(() -> form.createMessage(null));

            verifyAlert(Alert.AlertType.WARNING, "Selection Required", "No chat selected");
            verify(db, never()).create(any());
        }
    }
}
