# FamilyApp

Aplikacja mobilna Android (Java, MVVM, Firebase) do zarządzania grupą: planowania wydarzeń w kalendarzu, śledzenia ukończonych zadań, rywalizacji oraz sklepu nagród z historią zakupów.

## Funkcje

* **Autoryzacja i profil użytkownika**
  * Rejestracja, logowanie, reset hasła oraz wylogowanie przez Firebase Auth.
  * Synchronizacja profilu.
* **Grupy i członkowie**
  * Tworzenie, przeglądanie, opuszczanie i usuwanie grup (akcje administracyjne dla twórcy/admina).
  * Kopiowanie ID grupy jako kodu zaproszenia.
  * Wybór grup uwzględnianych w kalendarzu (`groupSelectedForCalendar`).
  * Podgląd członków w czasie rzeczywistym, aktualizacja punktów w grupie oraz przejście do listy ukończonych zadań wybranego członka grupy.
* **Wydarzenia i kalendarz**
  * Tworzenie wydarzeń z datą rozpoczęcia/zakończenia, opisem, punktami oraz przypisaniem do konkretnego członka, wszystkich lub losowo wybranej osoby.
  * Ważone losowanie wykonawcy zadania uwzględniające obciążenie z ostatnich 2 dni (przypisane i ukończone zadania).
  * Widok dzienny osi czasu z kolorowaniem według grupy.
  * Kończenie wydarzeń z naliczaniem punktów, usuwanie wydarzeń przez twórcę oraz lokalne sprzątanie starych ukończonych eventów po 30 dniach.
* **Sklep i historia zakupów**
  * Sklep przypisany do grupy z przedmiotami i cenami w punktach.
  * Dodawanie, aktualizowanie i usuwanie przedmiotów przez administratora grupy.
  * Transakcyjny zakup sprawdzający saldo punktów, odejmujący punkty w danej grupie i zapisujący wpis w subkolekcji `purchases`.

## Architektura i stack technologiczny

* **Język:** Java
* **Wzorzec:** MVVM (`ViewModel`, `LiveData`, ViewBinding)
* **Nawigacja:** Jetpack Navigation Component (`BottomNavigationView`, `NavController`)
* **Backend:** Firebase Authentication, Cloud Firestore (`SnapshotListener`, `WriteBatch`, transakcje)
* **UI:** Material Components, `RecyclerView`, własny komponent osi czasu `DayTimelineView`

## Struktura projektu

* `data/` — modele danych: `Event`, `Group`, `User`, `Shop`, `ShopPurchase`, pomocnicze czyszczenie `ExpiredEventCleanup`.
* `ui/event/` — obsługa wydarzeń: `EventCreationFragment`, `EventCreationViewModel`, `EventFragment`, `EventViewModel`, `CompletedEventsFragment`, `CompletedEventsViewModel`, `CompletedEventsAdapter`.
* `ui/group/` — widok grupy i członków: `GroupFragment`, `GroupViewModel`, `GroupMembersAdapter` (oraz powiązane widoki list grup).
* `ui/home/` — kalendarz i oś czasu: `HomeFragment`, `HomeViewModel`, `DayTimelineView`.
* `ui/shop/` — sklep: `ShopFragment`, `ShopViewModel`, `ShopCreationFragment`, `ShopCreationViewModel`, `ShopItemsAdapter`, `PurchaseHistoryAdapter`.
* `ui/user/` — konto użytkownika: `UserFragment`, `UserViewModel`.
* `MainActivity.java` — konfiguracja `Toolbar`, `BottomNavigationView`.

## Model danych Firestore

* `users/{uid}` — dane profilu, lista `groups`, mapa `groupSelectedForCalendar`, mapa `points` (`groupId -> int`).
* `groups/{groupId}` — `uid`, `name`, `admin`, lista `members`.
* `events/{eventId}` — `uid`, `name`, `content`, `startingDate`, `endingDate`, `creationDate`, `createdBy`, `assignedTo`, `completion`, `completedBy`, `points`, `groupId`, `expiresAt`.
* `shops/{groupId}` — `uid`, `groupUid`, mapa `items` (`nazwa -> cena`).
* `shops/{groupId}/purchases/{purchaseId}` — `id`, `buyerUid`, `buyerName`, `itemTitle`, `price`, `purchasedAt`.

## Uruchomienie

* Pobranie najnowszej wersji pliku apk z zakładki [releases](https://github.com/slaw1223/FamilyApp/releases).
* Przeniesienie pliku apk na urządzenie mobilne z systemem Android.
* Uruchomienie pliku na urządzeniu i poczekanie na zainstalowanie aplikacji.
* Uruchomienie aplikacji poprzez kliknięcie na ikonę zainstalowanej aplikacji w zasobniku aplikacji.
