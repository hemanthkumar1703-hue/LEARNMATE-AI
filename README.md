# LEARNMATE AI – On-Device Personalised Learning Ecosystem

An end-to-end **On-Device AI-Powered Personalised Learning Platform** designed to transform how students learn, practise, evaluate, and improve their knowledge using artificial intelligence.

LEARNMATE AI aims to build an integrated learning ecosystem using **Llama, ExecuTorch, Kotlin, Jetpack Compose, and Android** to deliver personalised learning experiences directly on ARM-based smartphones without requiring an internet connection.

---

## 1. Business Problem

### Target Users

LEARNMATE AI is designed for:

- School students
- College and university students
- Competitive examination aspirants
- Independent and self-paced learners

### Problem

Traditional learning platforms often provide standardised learning experiences that do not adapt effectively to individual students.

Students face several challenges:

- Different students have different learning speeds and capabilities.
- Personalised tutoring is not affordable or accessible to everyone.
- Students struggle to identify their knowledge gaps.
- Most AI-powered learning tools depend on continuous internet connectivity.
- Learning progress is often distributed across multiple platforms.
- Students need explanations and assessments suited to their individual understanding.
- Language barriers can make quality educational resources less accessible.

### Example

A student learning Python programming struggles with recursion.

A conventional learning platform provides the same explanation and exercises to every student.

LEARNMATE AI aims to:

1. Identify the student's learning difficulty.
2. Explain recursion using an appropriate level of complexity.
3. Provide practical examples.
4. Generate practice questions.
5. Evaluate the student's understanding.
6. Identify remaining knowledge gaps.
7. Adapt the next learning activity based on performance.

Another student preparing for a competitive examination may need a different learning pathway.

LEARNMATE AI aims to adapt the learning experience to that student's goals, progress, and performance.

### Business Goal

Build an intelligent, offline-first learning ecosystem that:

1. Provides personalised learning pathways.
2. Offers AI-powered tutoring and explanations.
3. Generates adaptive assessments.
4. Tracks student performance and progress.
5. Identifies knowledge gaps.
6. Supports multiple Indian languages.
7. Runs its core AI learning capabilities directly on the device.
8. Provides an integrated learning experience for different categories of students.

---

## 2. Why This Is an On-Device AI Project

LEARNMATE AI is not intended to be just another educational chatbot.

The objective is to create a complete AI-powered learning companion that operates locally on the student's device.

The proposed development approach:

```text
Student Requirements
        ↓
Learning Profile
        ↓
Personalised Learning Pathway
        ↓
On-Device AI Tutor
        ↓
Adaptive Assessment
        ↓
Performance Evaluation
        ↓
Knowledge Gap Identification
        ↓
Learning Analytics
        ↓
Updated Learning Pathway
```

### Why On-Device AI?

Traditional cloud-based AI applications depend on internet connectivity and remote model inference.

LEARNMATE AI follows an offline-only approach.

Key objectives:

- **Offline Accessibility:** Learning without internet connectivity.
- **Privacy:** Keep learning interactions and student data on the device.
- **Personalisation:** Adapt learning activities using locally available learning information.
- **Accessibility:** Support students with different learning requirements.
- **Availability:** Make learning assistance available whenever required.

---

## 3. System Architecture

### High-Level Architecture

```text
              ┌──────────────────────────┐
              │       STUDENT            │
              │ School / College / Exams │
              └────────────┬─────────────┘
                           │
                           ▼
              ┌──────────────────────────┐
              │     ANDROID APPLICATION  │
              │     Kotlin + Compose     │
              └────────────┬─────────────┘
                           │
                           ▼
              ┌──────────────────────────┐
              │    LEARNING ECOSYSTEM    │
              ├──────────────────────────┤
              │  Learning Profile        │
              │  AI Tutor                │
              │  Learning Pathways       │
              │  Adaptive Assessments    │
              │  Learning Analytics      │
              └────────────┬─────────────┘
                           │
                           ▼
              ┌──────────────────────────┐
              │      AI INFERENCE        │
              │                          │
              │   Llama Family Model     │
              │   ExecuTorch Runtime     │
              └────────────┬─────────────┘
                           │
                           ▼
              ┌──────────────────────────┐
              │      LOCAL DATA          │
              │                          │
              │  Student Learning Data   │
              │  Assessment Results      │
              │  Learning Progress       │
              │  Learning Preferences    │
              └──────────────────────────┘
```

### Architecture Components

| Component | Technology | Responsibility |
|---|---|---|
| Mobile Application | Android | Main learning platform |
| UI Development | Kotlin + Jetpack Compose | User interface |
| AI Model | Llama family | AI-powered learning assistance |
| AI Runtime | ExecuTorch | On-device model execution |
| Processing | ARM-based Android device | Local AI inference |
| Learning Data | Local storage | Student learning information |
| Personalisation | Adaptive learning engine | Learning pathway adaptation |
| Analytics | Learning analytics module | Performance tracking |

*The architecture represents the proposed system design. Specific storage, inference, and personalisation implementations will be documented as they are developed.*

---

## 4. Core Learning Workflow

LEARNMATE AI is designed around an integrated learning cycle.

```text
             STUDENT
                │
                ▼
       ┌─────────────────┐
       │ Student Profile │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ Learning Goals  │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ Personalised    │
       │ Learning Path   │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ AI Tutor        │
       │ Llama +         │
       │ ExecuTorch      │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ Learning        │
       │ Activities      │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ Adaptive        │
       │ Assessment      │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ Performance     │
       │ Evaluation      │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ Learning Gap    │
       │ Identification  │
       └────────┬────────┘
                │
                ▼
       ┌─────────────────┐
       │ Update Learning │
       │ Pathway         │
       └────────┬────────┘
                │
                └──────→ Repeat Learning Cycle
```

### 4.1 Personalised Learning Pathways

The system aims to understand:

- Student learning objectives.
- Existing knowledge.
- Learning progress.
- Areas requiring improvement.
- Individual learning preferences.

Based on these inputs, LEARNMATE AI will generate personalised learning pathways.

### 4.2 AI Tutor

The AI Tutor is designed to provide:

- Concept explanations.
- Step-by-step problem-solving assistance.
- Examples and practical applications.
- Follow-up questions.
- Topic clarification.
- Learning guidance.

The Llama family model will power the AI assistance through on-device inference.

### 4.3 Adaptive Assessments

The assessment engine aims to:

- Generate practice questions.
- Evaluate student responses.
- Identify incorrect concepts.
- Adjust question difficulty.
- Recommend additional practice.

### 4.4 Learning Analytics

The learning analytics module aims to track:

- Learning progress.
- Assessment performance.
- Topic-wise understanding.
- Knowledge gaps.
- Learning improvement over time.

### 4.5 Multilingual Learning

LEARNMATE AI aims to support Indian languages to make AI-powered education more accessible.

---

## 5. Main Technology Stack

| Layer | Technology | Purpose |
|---|---|---|
| Mobile Platform | Android | Application platform |
| Programming Language | Kotlin | Android development |
| UI Framework | Jetpack Compose | Modern Android UI |
| AI Model | Llama family | Learning assistance |
| AI Inference | ExecuTorch | On-device model deployment |
| Hardware | ARM-based Android smartphone | Local model execution |
| Architecture | Modular Android architecture | Feature organisation |

### Required AI Technologies

**Llama**

The Llama family model serves as the AI foundation for the learning assistant, providing educational explanations and learning guidance.

**ExecuTorch**

ExecuTorch is intended to deploy and execute the selected model locally on supported Android hardware.

---

## 6. Project Structure

The current repository follows a modular Android project structure.

```text
LEARNMATE-AI/
│
├── app/
│   └── src/
│       └── main/
│
├── core/
│   └── Shared application components
│
├── feature/
│   └── Learning feature modules
│
├── docs/
│   └── Project documentation
│
├── gradle/
│   └── Gradle configuration
│
├── .gitignore
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

The structure will evolve as additional learning modules and AI capabilities are implemented.

---

## 7. Development Setup

### Prerequisites

- Android Studio
- JDK compatible with the project's Gradle configuration
- Android SDK
- Kotlin
- ARM-based Android device for target-device testing
- Git

### Step 1 — Clone Repository

```bash
git clone https://github.com/hemanthkumar1703-hue/LEARNMATE-AI.git
```

### Step 2 — Open Project

Open Android Studio.

Select:

```text
File → Open → LEARNMATE-AI
```

Allow Gradle synchronisation to complete.

### Step 3 — Configure Android Device

Enable Developer Options and USB Debugging on your Android device.

Connect the device to your computer.

Alternatively, use an Android emulator for application development and UI testing.

### Step 4 — Run Application

In Android Studio:

```text
Run → Run 'app'
```

Or use the Gradle wrapper from the project directory:

Windows:

```powershell
.\gradlew.bat assembleDebug
```

Linux/macOS:

```bash
./gradlew assembleDebug
```

*Actual model execution requires the Llama and ExecuTorch integration to be implemented and configured.*

---

## 8. Learning Demonstration Scenarios

### Demo A — Personalised Learning

Student asks:

> I want to learn Python programming from the basics.

Expected learning experience:

```text
Student Goal
     ↓
Learning Profile
     ↓
Knowledge Assessment
     ↓
Personalised Learning Pathway
     ↓
Topic Recommendations
```

Teaching objective:

Provide a structured learning experience based on the student's existing knowledge and goals.

### Demo B — AI Tutoring

Student asks:

> Explain recursion in Python with an example.

Expected learning experience:

```text
Student Question
      ↓
On-Device AI Inference
      ↓
Concept Explanation
      ↓
Practical Example
      ↓
Follow-up Learning
```

Teaching objective:

Provide interactive explanations and help students understand difficult concepts.

### Demo C — Adaptive Assessment

Student completes a mathematics assessment.

Expected learning experience:

```text
Assessment
     ↓
Evaluate Answers
     ↓
Analyse Performance
     ↓
Identify Weak Topics
     ↓
Recommend Practice
```

Teaching objective:

Identify knowledge gaps and adapt subsequent learning activities.

### Demo D — Multilingual Learning

Student requests an explanation in an Indian language.

Expected learning experience:

```text
Student Language Preference
          ↓
Language Processing
          ↓
AI Learning Assistance
          ↓
Local Response
```

Teaching objective:

Make educational assistance more accessible across language preferences.

*Language coverage and model performance will depend on the selected model and supported runtime configuration.*

### Demo E — Offline Learning

Student opens the application without internet connectivity.

Expected learning objective:

```text
Open Application
       ↓
Load Local Resources
       ↓
Run Local AI Model
       ↓
Provide Learning Assistance
       ↓
Save Local Progress
```

Teaching objective:

Demonstrate the offline-first learning experience without cloud inference or external search dependencies.

---

## 9. Privacy and Offline-First Design

LEARNMATE AI is designed around offline-only operation.

Its privacy objectives include:

- Local AI model execution.
- Local processing of learning interactions.
- Local student progress storage.
- No dependency on cloud-based AI inference.
- Reduced exposure of personal learning information to external services.

The implementation will be evaluated to ensure the complete learning workflow operates without an internet connection.

---

## 10. Development Roadmap

| Phase | Development Milestone | Status |
|---|---|---|
| 1 | Android application foundation | In development |
| 2 | Core application architecture | Planned |
| 3 | Student learning profiles | Planned |
| 4 | Llama model integration | Planned |
| 5 | ExecuTorch on-device deployment | Planned |
| 6 | AI Tutor implementation | Planned |
| 7 | Personalised learning pathways | Planned |
| 8 | Adaptive assessment engine | Planned |
| 9 | Learning analytics | Planned |
| 10 | Indian language support | Planned |
| 11 | Complete offline integration | Planned |
| 12 | Testing and optimisation | Planned |

---

## 11. Expected Project Deliverables

- Android application.
- Source code.
- On-device Llama model integration.
- ExecuTorch deployment.
- Personalised learning ecosystem.
- Technical architecture documentation.
- Technical project report.
- Demonstration video.

---

## 12. Project Vision

LEARNMATE AI aims to make personalised AI-powered education accessible to students everywhere.

By combining on-device artificial intelligence, adaptive learning, and multilingual accessibility, the project seeks to create a learning ecosystem that works independently of continuous internet connectivity.

**Learn Smarter. Learn Personally. Learn Anywhere.**

---

## 13. Project Information

| Field | Details |
|---|---|
| Project Name | LEARNMATE AI |
| Domain | Artificial Intelligence / Education Technology |
| Platform | Android |
| AI Model | Llama |
| AI Runtime | ExecuTorch |
| Development Language | Kotlin |
| UI Framework | Jetpack Compose |
| Deployment Target | ARM-based Android smartphones |
| Operating Approach | Offline-only |
| Project Status | Under Development |

**Repository:** https://github.com/hemanthkumar1703-hue/LEARNMATE-AI

