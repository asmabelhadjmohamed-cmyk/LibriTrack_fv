# Libritrack Firestore Sample Data - Quick Reference

## 📊 Data Summary

### Users (6 records)
| UserID | Email | Level | Role |
|--------|-------|-------|------|
| user001 | ahmed.ben@university.edu | Licence | student |
| user002 | fatima.khal@university.edu | Mastere | student |
| user003 | sara.med@university.edu | Cycle | student |
| user004 | karim.ali@university.edu | Doctorat | student |
| user005 | mariam.tz@university.edu | Prepa | student |
| admin001 | admin@library.university.edu | Licence | admin |

### Libraries (4 records)
| LibraryID | Name | Level | Closing Hour |
|-----------|------|-------|--------------|
| lib001 | Main Library - Licence Wing | Licence | 18:00 |
| lib002 | Advanced Studies Library - Mastere Wing | Mastere | 20:00 |
| lib003 | Research Library - Doctorat Wing | Doctorat | 22:00 |
| lib004 | Preparation Library - Prepa Wing | Prepa | 17:00 |

### Desks (13 records)
| DeskID | Library | Status | Notes |
|--------|---------|--------|-------|
| desk_lib001_001 | lib001 | free | - |
| desk_lib001_002 | lib001 | occupied | - |
| desk_lib001_003 | lib001 | reserved | Currently has active reservation |
| desk_lib001_004 | lib001 | free | - |
| desk_lib001_005 | lib001 | free | - |
| desk_lib002_001 | lib002 | free | - |
| desk_lib002_002 | lib002 | occupied | - |
| desk_lib002_003 | lib002 | free | - |
| desk_lib002_004 | lib002 | reserved | Currently has active reservation |
| desk_lib003_001 | lib003 | free | - |
| desk_lib003_002 | lib003 | occupied | - |
| desk_lib004_001 | lib004 | free | - |
| desk_lib004_002 | lib004 | free | - |

### Reservations (8 records)
| ResID | UserID | DeskID | Date | Time | Duration | Status | CheckIn |
|-------|--------|--------|------|------|----------|--------|---------|
| res001 | user001 | desk_lib001_003 | 2026-04-15 | 09:00 | 3h | active | ✓ |
| res002 | user002 | desk_lib002_004 | 2026-04-15 | 14:00 | 4h | active | ✗ |
| res003 | user003 | desk_lib001_001 | 2026-04-16 | 10:00 | 2h | active | ✗ |
| res004 | user004 | desk_lib003_001 | 2026-04-15 | 16:00 | 5h | active | ✓ |
| res005 | user001 | desk_lib001_002 | 2026-04-14 | 08:00 | 3h | completed | ✓ |
| res006 | user005 | desk_lib004_001 | 2026-04-17 | 15:00 | 2h | active | ✗ |
| res007 | user002 | desk_lib002_001 | 2026-04-13 | 11:00 | 4h | completed | ✓ |
| res008 | user003 | desk_lib001_004 | 2026-04-12 | 09:30 | 3h | cancelled | ✗ |

## 🚀 Quick Import Steps

### Option 1: Firebase Console (Easiest for Testing)
1. Open https://console.firebase.google.com/
2. Select project "libritrack-55c60"
3. Go to Firestore Database
4. Create each collection and add documents manually using the data above

### Option 2: Python Script
```bash
# Install dependencies
pip install firebase-admin

# Run the import script (update service account key path first)
python3 import_sample_data.py
```

### Option 3: Firebase CLI
```bash
npm install -g firebase-tools
firebase login
firebase firestore:import firestore_sample_data.json --project=libritrack-55c60
```

## 🧪 Test Scenarios

### Scenario 1: View Available Desks
- Query `desks` collection where `status = 'free'`
- Filter by `libraryId` if needed
- **Expected Result:** Multiple free desks across different libraries

### Scenario 2: Make a Reservation
- Select user: user005 (Prepa level)
- Select library: lib004 (Prepa library)
- Select date: 2026-04-18
- Select desk: desk_lib004_001 (currently free)
- Create reservation for 2 hours starting at 10:00

### Scenario 3: Check-in to Reservation
- Use res001 (already checked in) and res002 (not checked in)
- Toggle `checkIn` boolean
- Verify desk status updates to "occupied"

### Scenario 4: View Reservation History
- For user001: Should see res001 (active), res005 (completed)
- Filter by date range to see historical data

### Scenario 5: Admin Functions
- Use admin001 for admin operations
- Manage desk statuses
- View all library statistics

## 📱 App User Credentials (If Using Auth)

For testing login functionality:

| Email | Password | Level | Role |
|-------|----------|-------|------|
| ahmed.ben@university.edu | password123 | Licence | student |
| fatima.khal@university.edu | password123 | Mastere | student |
| admin@library.university.edu | password123 | Licence | admin |

*Note: Set your own passwords - these are just examples*

## 🔐 Firestore Security Rules for Testing

Temporarily allow read/write for testing:
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if true;  // ⚠️ Only for testing!
    }
  }
}
```

For production, implement proper authentication rules.

## 📝 Notes

- All sample data is fictional and for testing purposes only
- Dates are set around 2026-04-15 for consistency
- Times are in 24-hour format
- Modify IDs and values as needed for your testing
- Keep track of which data you've modified for consistency


