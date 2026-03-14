import json
import os
import random
import time
from datetime import datetime, timezone

from kafka import KafkaAdminClient, KafkaProducer
from kafka.admin import NewTopic
from kafka.errors import TopicAlreadyExistsError


BOOTSTRAP_SERVERS = os.getenv("BOOTSTRAP_SERVERS", "localhost:9092")
TOPIC_NAME = os.getenv("TOPIC_NAME", "visualizer-events")
PARTITION_COUNT = int(os.getenv("PARTITION_COUNT", "3"))
MESSAGE_INTERVAL_SECONDS = float(os.getenv("MESSAGE_INTERVAL_SECONDS", "1"))


def ensure_topic() -> None:
    admin = KafkaAdminClient(bootstrap_servers=BOOTSTRAP_SERVERS)
    try:
        admin.create_topics(
            new_topics=[NewTopic(name=TOPIC_NAME, num_partitions=PARTITION_COUNT, replication_factor=1)],
            validate_only=False,
        )
    except TopicAlreadyExistsError:
        pass
    finally:
        admin.close()


def build_payload(index: int) -> dict:
    return {
        "eventId": index,
        "eventType": random.choice(["order.created", "payment.captured", "shipment.ready"]),
        "region": random.choice(["us-central", "us-east", "us-west"]),
        "priority": random.choice(["low", "normal", "high"]),
        "createdAt": datetime.now(timezone.utc).isoformat(),
        "value": random.randint(10, 500),
    }


def main() -> None:
    ensure_topic()
    producer = KafkaProducer(
        bootstrap_servers=BOOTSTRAP_SERVERS,
        key_serializer=lambda value: value.encode("utf-8"),
        value_serializer=lambda value: json.dumps(value).encode("utf-8"),
    )

    index = 0
    while True:
        key = f"customer-{index % PARTITION_COUNT}"
        producer.send(TOPIC_NAME, key=key, value=build_payload(index))
        producer.flush()
        index += 1
        time.sleep(MESSAGE_INTERVAL_SECONDS)


if __name__ == "__main__":
    main()
