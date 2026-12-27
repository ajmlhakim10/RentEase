# 🏠 RentEase

### Android Rental Property Management Application

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Language-Java-orange)
![Firebase](https://img.shields.io/badge/Backend-Firebase-FFCA28?logo=firebase&logoColor=black)
![MapLibre](https://img.shields.io/badge/Maps-MapLibre-396CB2)
![Version](https://img.shields.io/badge/Version-1.0-059669)

RentEase is an Android mobile application developed to simplify
the rental property search and management process in Malaysia.

The application connects tenants and landlords through a single
platform that supports property discovery, listing management,
location-based searches, rental cost estimation and viewing
appointment management.


## 📱 Application Screenshots

### Account Management

| Welcome | Login | Registration | Profile |
|:---:|:---:|:---:|:---:|
| ![Welcome](screenshots_cropped/welcome.png) | ![Login](screenshots_cropped/login.png) | ![Register](screenshots_cropped/register.png) | ![Profile](screenshots_cropped/profile.png) |

### Tenant Dashboard and Property Discovery

| Tenant Dashboard | Property Details | Explore Map | Saved Properties |
|:---:|:---:|:---:|:---:|
| ![Tenant Dashboard](screenshots_cropped/tenant_dashboard.png) | ![Property Details](screenshots_cropped/property_details.png) | ![Explore Map](screenshots_cropped/explore_map.png) | ![Saved Properties](screenshots_cropped/saved_properties.png) |

### Landlord Property Management

| Landlord Dashboard | Add Property | Manage Listings | Viewing Requests |
|:---:|:---:|:---:|:---:|
| ![Landlord Dashboard](screenshots_cropped/landlord_dashboard.png) | ![Add Property](screenshots_cropped/add_property.png) | ![Manage Listings](screenshots_cropped/manage_listings.png) | ![Viewing Requests](screenshots_cropped/viewing_requests.png) |

### Additional Features

| Rental Calculator | Request Viewing | My Viewings | Notifications |
|:---:|:---:|:---:|:---:|
| ![Calculator](screenshots_cropped/calculator.png) | ![Request Viewing](screenshots_cropped/request_viewing.png) | ![My Viewings](screenshots_cropped/my_viewings.png) | ![Notifications](screenshots_cropped/notifications.png) |


## 📌 Project Background

Finding suitable rental accommodation can be challenging due
to scattered property information, limited cost transparency
and inefficient communication between tenants and landlords.

RentEase addresses these challenges by integrating property
listings, interactive maps, communication tools and appointment
management within a centralised mobile application.

## 🎯 Objectives

- Develop a mobile platform connecting tenants and landlords.
- Simplify rental property searching and listing management.
- Enable location-based property discovery.
- Improve rental cost transparency.
- Facilitate property viewing appointment management.

## ✨ Features

### Tenant

- Browse available rental properties.
- Search properties by location, title and property type.
- Explore rental properties through an interactive map.
- Discover nearby properties using GPS.
- Save favourite properties.
- View property details and facilities.
- Calculate rental and initial move-in costs.
- Contact landlords through WhatsApp and phone calls.
- Request and cancel viewing appointments.
- Track viewing appointment status.

### Landlord

- Create new rental property listings.
- Upload property photos using the camera or gallery.
- Select property locations using an interactive map.
- Edit and delete property listings.
- Manage property availability.
- Monitor property statistics.
- Approve or reject viewing requests.
- Manage scheduled viewing appointments.

### Shared Features

- User registration and authentication.
- Role-based dashboard navigation.
- Automatic login and session management.
- Password recovery and password changes.
- Personal profile management.
- Profile picture management.
- In-app notifications.
- Android notification support.
- Internet connectivity monitoring.

## 📱 Mobile Computing Features

| Feature | Implementation |
|---|---|
| GPS and Location | Android Location Services |
| Interactive Maps | MapLibre SDK and OpenFreeMap |
| Camera | Android Camera Integration |
| Photo Gallery | Android Photo Picker |
| Notifications | Android Notification API |
| Connectivity | Android ConnectivityManager |
| Communication | WhatsApp and Phone Intents |
| Cloud Database | Firebase Cloud Firestore |

## 🛠️ Technology Stack

| Component | Technology |
|---|---|
| Programming Language | Java |
| Development Environment | Android Studio |
| User Interface | XML and Material Design 3 |
| Authentication | Firebase Authentication |
| Database | Cloud Firestore |
| Image Processing | Glide |
| Mapping | MapLibre SDK |
| Build System | Gradle |
| Minimum Android Version | Android 7.0 (API 24) |
| Version Control | Git and GitHub |

## 🗄️ Database Structure

RentEase uses Firebase Cloud Firestore to manage application data.

| Collection | Purpose |
|---|---|
| users | User profiles and account roles |
| properties | Rental property information |
| viewingRequests | Viewing appointment records |
| activeViewings | Active viewing request tracking |
| viewingSlots | Approved appointment slot management |

Additional subcollections store:

- Favourite properties
- User notifications
- Profile pictures
- Property photographs

## 💰 Rental Cost Calculator

The rental calculator helps tenants estimate their initial
financial commitment before renting a property.

The calculation considers:

- Monthly rental payment
- Security deposit
- Utility deposit
- Additional fees
- Number of housemates
- Monthly rental budget

## 🚀 Installation and Setup

### Prerequisites

- Android Studio
- Android SDK 36
- JDK 17 or a compatible Android Studio bundled JDK
- Firebase project
- Android device or emulator running Android 7.0 or above

### 1. Clone the repository

```bash
git clone https://github.com/ajmlhakim10/RentEase.git
```

### 2. Open the project

Open the cloned RentEase folder using Android Studio.

### 3. Configure Firebase

1. Create a Firebase project or obtain authorised access
   to the existing project.
2. Register an Android application using the package name
   `com.example.rentease`.
3. Enable email and password authentication.
4. Create a Cloud Firestore database.
5. Configure the required Firestore security rules.
6. Download the corresponding `google-services.json`.
7. Place the configuration file inside the `app/` directory.

### 4. Build and run

Sync the Gradle project and run the application on an
Android emulator or physical Android device.

To generate a debug APK on Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

## 🔐 Security and Privacy

- Firebase Authentication manages user credentials.
- Firestore security rules control database access.
- Role-based access separates tenant and landlord operations.
- Property management is restricted to the listing owner.
- User passwords are not stored in Firestore.

## 📋 Application Testing

The application has undergone group testing covering tenant
and landlord workflows.

Testing areas include:

- Authentication and account management
- Property creation, retrieval, updating and deletion
- Property searching and filtering
- Camera and gallery integration
- Location-based property discovery
- Viewing appointment management
- Notifications and connectivity handling

## 🔮 Future Enhancements

- Multiple photographs per property.
- Background push notifications.
- In-app messaging between tenants and landlords.
- Rental agreement management.
- Online rental payment integration.
- Personalised property recommendations.
- Tenant and landlord rating systems.

## 🎓 Academic Information

| Information | Details |
|---|---|
| University | Universiti Teknologi MARA (UiTM) |
| Programme | Bachelor of Information Technology (Hons.) |
| Programme Code | CDCS240 |
| Course | ICT602 |
| Project Type | Group Project |
| Application Name | RentEase |
| Application Version | 1.0 |

## 👥 Development Team

Developed as a collaborative academic project by students
of Universiti Teknologi MARA (UiTM).

---

**RentEase — Making rental property management easier.**

Developed for educational and academic purposes.
