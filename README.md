# KittyTask

KittyTask is a Java Swing desktop app for organizing tasks and focus sessions.

## Features

- Add, edit, delete, search, and filter tasks by status.
- Set due dates and mark tasks as complete.
- Use a focus timer with 25-, 15-, and 5-minute presets or a custom duration.
- Choose an optional rain sound and switch between visual themes.
- Dictate text and use voice commands with offline Vosk speech recognition.
- Use a webcam for ASL finger-spelling input through a Python helper and an ONNX classifier.
- Save task data in `taches.txt` in the application's working directory.

## Requirements

- Java Development Kit (JDK) 17 or later
- Apache Maven
- A microphone for voice input
- Python 3 and a webcam for ASL input

Install the Python packages used by the ASL helper:

```bash
python -m pip install mediapipe opencv-python numpy onnxruntime
```

On Windows, `py -3 -m pip install mediapipe opencv-python numpy onnxruntime` can be used instead.

## Build and run

From the project root, start the application with Maven:

```bash
mvn compile exec:java
```

## Keyboard shortcuts

- `Ctrl+M` — toggle microphone dictation.
- `Ctrl+T` — toggle spoken feedback.
- `Ctrl+G` — toggle ASL input.

## Included models

The repository includes the Vosk speech model, MediaPipe hand-landmarker task file, and ONNX ASL classifier files used by the app:

- `vosk-model-small-en-us-0.15/`
- `hand_landmarker.task`
- `mlp_asl.onnx`
- `mlp_classes.json`
