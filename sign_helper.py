#!/usr/bin/env python3

import os
import sys
import time
import json
import string
import faulthandler
from collections import Counter, deque

faulthandler.enable()

MODEL_FILE = "hand_landmarker.task"
ONNX_FILE = "mlp_asl.onnx"
CLASSES_FILE = "mlp_classes.json"

MODEL_URL = (
    "https://storage.googleapis.com/mediapipe-models/hand_landmarker/"
    "hand_landmarker/float16/1/hand_landmarker.task"
)

CONFIDENCE_THRESHOLD = 0.75
ALLOWED_LETTERS = set(string.ascii_uppercase)

CONNECTIONS = [
    (0, 1), (1, 2), (2, 3), (3, 4),
    (0, 5), (5, 6), (6, 7), (7, 8),
    (5, 9), (9, 10), (10, 11), (11, 12),
    (9, 13), (13, 14), (14, 15), (15, 16),
    (13, 17), (17, 18), (18, 19), (19, 20),
    (0, 17)
]


def say(kind, message):
    print(f"{kind} {message}", flush=True)


class Smoother:

    def __init__(self, size=10, needed=6):
        self.hist = deque(maxlen=size)
        self.needed = needed

    def update(self, letter):
        self.hist.append(letter)
        best, count = Counter(self.hist).most_common(1)[0]
        if best is not None and count >= self.needed:
            return best
        return None


class Hold:

    def __init__(self, hold=0.75, repeat=1.8):
        self.hold = hold
        self.repeat = repeat
        self.cur = None
        self.t0 = 0.0
        self.last = None

    def progress(self, now):
        if self.cur is None or self.last is not None:
            return 0.0
        return min(1.0, (now - self.t0) / self.hold)

    def update(self, letter, now):
        if letter != self.cur:
            self.cur = letter
            self.t0 = now
            self.last = None
            return None

        if letter is None:
            return None

        if self.last is None:
            if now - self.t0 >= self.hold:
                self.last = now
                return letter
        elif now - self.last >= self.repeat:
            self.last = now
            return letter

        return None


def normalize_landmarks(pts, np):
    points = np.asarray(pts, dtype=np.float32)

    if points.shape != (21, 3):
        return None

    points = points - points[0]
    scale = np.linalg.norm(points[9])

    if scale < 1e-6:
        return None

    points = points / scale
    return points.reshape(1, 63).astype(np.float32)


def load_classifier():
    import numpy as np
    import onnxruntime as ort

    here = os.path.dirname(os.path.abspath(__file__))
    model_path = os.path.join(here, ONNX_FILE)
    classes_path = os.path.join(here, CLASSES_FILE)

    if not os.path.isfile(model_path):
        raise RuntimeError(f"Missing model: {model_path}")

    if not os.path.isfile(classes_path):
        raise RuntimeError(f"Missing classes file: {classes_path}")

    with open(classes_path, "r", encoding="utf-8") as file:
        classes = json.load(file)

    if not isinstance(classes, list) or len(classes) not in (26, 36):
        raise RuntimeError(
            "Expected ASL classes list in mlp_classes.json (26 letters A-Z or 36 classes 0-9, A-Z)."
        )

    session = ort.InferenceSession(
        model_path,
        providers=["CPUExecutionProvider"]
    )

    model_input = session.get_inputs()[0]

    if len(model_input.shape) != 2 or model_input.shape[-1] != 63:
        raise RuntimeError(
            f"Unexpected ONNX input shape: {model_input.shape}. Expected [1, 63]."
        )

    input_name = model_input.name
    say("STATUS", "ONNX ASL alphabet classifier loaded.")

    def predict(pts):
        if pts is None:
            return None, 0.0

        data = normalize_landmarks(pts, np)
        if data is None:
            return None, 0.0

        output = session.run(None, {input_name: data})[0]
        output = np.asarray(output).reshape(-1)

        if len(output) != len(classes):
            raise RuntimeError(
                f"Model returned {len(output)} outputs, but there are {len(classes)} classes."
            )

        exp = np.exp(output - np.max(output))
        probabilities = exp / np.sum(exp)

        index = int(np.argmax(probabilities))
        confidence = float(probabilities[index])
        label = str(classes[index]).strip().upper()

        if confidence < CONFIDENCE_THRESHOLD or label not in ALLOWED_LETTERS:
            return None, confidence

        return label, confidence

    return predict


def make_detector():
    import mediapipe as mp
    import numpy as np
    import urllib.request

    here = os.path.dirname(os.path.abspath(__file__))

    if hasattr(mp, "solutions") and hasattr(mp.solutions, "hands"):
        say("STATUS", "Using MediaPipe Hands.")

        hands = mp.solutions.hands.Hands(
            static_image_mode=False,
            max_num_hands=1,
            model_complexity=0,
            min_detection_confidence=0.6,
            min_tracking_confidence=0.5
        )

        def detect(rgb):
            result = hands.process(rgb)
            if not result.multi_hand_landmarks:
                return None
            return [
                (landmark.x, landmark.y, landmark.z)
                for landmark in result.multi_hand_landmarks[0].landmark
            ]

        def close():
            hands.close()

        return detect, close

    say("STATUS", "Using MediaPipe Tasks VIDEO mode.")

    from mediapipe.tasks import python as mp_python
    from mediapipe.tasks.python import vision

    model_path = os.path.join(here, MODEL_FILE)

    if not os.path.isfile(model_path):
        say("STATUS", "Downloading hand detection model...")
        urllib.request.urlretrieve(MODEL_URL, model_path)

    options = vision.HandLandmarkerOptions(
        base_options=mp_python.BaseOptions(model_asset_path=model_path),
        num_hands=1,
        min_hand_detection_confidence=0.6,
        min_hand_presence_confidence=0.5,
        min_tracking_confidence=0.5,
        running_mode=vision.RunningMode.VIDEO
    )

    landmarker = vision.HandLandmarker.create_from_options(options)
    last_timestamp = -1

    def detect(rgb):
        nonlocal last_timestamp

        timestamp = time.monotonic_ns() // 1_000_000
        if timestamp <= last_timestamp:
            timestamp = last_timestamp + 1
        last_timestamp = timestamp

        image = mp.Image(
            image_format=mp.ImageFormat.SRGB,
            data=np.ascontiguousarray(rgb)
        )

        result = landmarker.detect_for_video(image, timestamp)
        if not result.hand_landmarks:
            return None

        return [
            (landmark.x, landmark.y, landmark.z)
            for landmark in result.hand_landmarks[0]
        ]

    def close():
        landmarker.close()

    return detect, close


def main():
    import cv2

    args = sys.argv[1:]
    preview = "--no-preview" not in args
    camera = 0

    if "--camera" in args:
        index = args.index("--camera")
        if index + 1 >= len(args):
            say("ERROR", "Missing camera number.")
            return 1
        camera = int(args[index + 1])

    detector_close = None
    cap = None

    try:
        cv2.setNumThreads(1)

        say("STATUS", "Loading ASL alphabet classifier...")
        predict = load_classifier()

        say("STATUS", "Initializing hand detector...")
        detect, detector_close = make_detector()

        say("STATUS", "Opening webcam...")

        if sys.platform.startswith("win"):
            cap = cv2.VideoCapture(camera, cv2.CAP_DSHOW)
        else:
            cap = cv2.VideoCapture(camera)

        if not cap.isOpened():
            raise RuntimeError(f"Cannot open camera {camera}.")

        cap.set(cv2.CAP_PROP_BUFFERSIZE, 1)

        smoother = Smoother()
        hold = Hold()

        say("STATUS", "ASL alphabet ready (A-Z; J/Z require motion).")

        failures = 0
        first_frame = True
        first_detection = True

        while True:
            ok, frame = cap.read()

            if not ok:
                failures += 1
                if failures > 60:
                    raise RuntimeError("Camera stopped sending images.")
                continue

            failures = 0

            if first_frame:
                say("STATUS", "Webcam frame received.")
                first_frame = False

            frame = cv2.flip(frame, 1)
            rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
            pts = detect(rgb)

            if first_detection:
                say("STATUS", "MediaPipe detection working.")
                first_detection = False

            raw, confidence = predict(pts) if pts else (None, 0.0)
            letter = smoother.update(raw)

            now = time.time()
            sent = hold.update(letter, now)

            if sent and sent in ALLOWED_LETTERS:
                say("LETTER", sent)

            if preview:
                h, w = frame.shape[:2]

                if pts:
                    xy = [
                        (int(point[0] * w), int(point[1] * h))
                        for point in pts
                    ]

                    for a, b in CONNECTIONS:
                        cv2.line(frame, xy[a], xy[b], (80, 200, 120), 2)

                    for point in xy:
                        cv2.circle(frame, point, 4, (60, 60, 230), -1)

                text = (
                    f"Letter: {letter} ({confidence:.0%})"
                    if letter else "Show an ASL letter (A-Z)"
                )

                cv2.rectangle(frame, (0, 0), (w, 40), (30, 30, 30), -1)
                cv2.putText(
                    frame,
                    text,
                    (10, 27),
                    cv2.FONT_HERSHEY_SIMPLEX,
                    0.8,
                    (255, 255, 255),
                    2
                )

                progress = hold.progress(now)
                cv2.rectangle(
                    frame,
                    (0, h - 10),
                    (int(w * progress), h),
                    (80, 200, 120),
                    -1
                )

                cv2.imshow("KittyTask ASL Alphabet", frame)

                key = cv2.waitKey(1) & 0xFF
                if key in (ord("q"), 27):
                    break

    except KeyboardInterrupt:
        pass

    except Exception as ex:
        say("ERROR", f"{type(ex).__name__}: {ex}")
        return 1

    finally:
        if cap is not None:
            cap.release()

        if preview:
            cv2.destroyAllWindows()

        if detector_close is not None:
            detector_close()

    say("STATUS", "ASL helper stopped.")
    return 0


if __name__ == "__main__":
    sys.exit(main())