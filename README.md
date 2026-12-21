A high-performance event-processing framework for Java 21 that guarantees virtual single-threaded access to agents, reducing synchronization overhead while supporting low-latency event delivery and access to historic and live event streams. Durable event persistence is not yet available.

## Table of Contents

- [Overview](#overview)
- [Features](#features)
- [Quick Start](#quick-start)
- [Essential Information](#essential-information)
- [Learning efs](#learning-efs)
- [efs Background](#efs-background)
- [Glossary](#glossary)

## Overview

efs - Event File System is an _evolving_ framework for reliable,
low-latency event persistence and delivery between publishing
and subscribing agents.

The name "evolving" reflects the fact that the project is still
maturing: enough functionality is already in place to justify an
initial release, but the design and implementation continue to grow.
This first release centers on the dispatcher framework, which delivers
events to agents in a virtual single-threaded manner. Virtual
single-threading means that although an agent may run on different
threads over its lifetime, it is guaranteed to be accessed by only
one thread at any given moment. That removes the need for most
synchronization primitives and avoids the contention and context-switching
penalties that often come with locking.

A second key component is the activator, which uses the dispatcher to
start and activate agents (`IEfsActivateAgent` extends `IEfsAgent`).
Activator addresses a common problem: an agent may begin activation on one
thread while also receiving events on dispatcher threads before that
activation sequence has fully completed. By moving activation through the
agent's dispatcher, efs preserves the virtual single-threading guarantee.
Any events posted while activation is still in progress are delivered only
after activation has completed.

## Features

- **Virtual Single-Threaded Execution**: Agents are accessed by
  only one thread at any given moment, reducing synchronization overhead.
- **Low-Latency Event Delivery**: Optimized for high-performance
  event processing.
- **Event History and Delivery**: Supports historic, live, and
  combined event streams. Durable event persistence is planned
  but is not available in 0.8.1.
- **Java 21 Native**: Built for modern Java and its latest
  language features.
- **Async Logging**: Integrated asynchronous logging via `EfsDispatcher`
  for non-blocking log operations.
- **Flexible Configuration**: JSON-based configuration using
  Typesafe Config.
- **Activation Management**: Thread-safe agent lifecycle
  management across stopped, standby, and active states.

## Quick Start

### Installation

efs requires Java 21. Binary releases are available from
[Maven Central Repository](https://mvnrepository.com/repos/central).

**Maven:**

The project uses a BOM (Bill of Materials) for dependency
management, making it easy to pull in the required components:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.github.cwrapp</groupId>
            <artifactId>efs-bom</artifactId>
            <version>0.8.1</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>

<dependencies>
    <dependency>
        <groupId>io.github.cwrapp</groupId>
        <artifactId>efs-dispatcher</artifactId>
    </dependency>
</dependencies>
```

Importing the BOM manages module versions; it does not add efs modules to your
application. Add each module you use as a dependency, as shown above.

### Basic Example

Build a dispatcher, then register an application-defined `IEfsAgent` with its
name:

```java
import org.efs.dispatcher.EfsDispatcher;
import org.efs.dispatcher.IEfsAgent;

EfsDispatcher.builder("Orders").build();

IEfsAgent orders = new OrderAgent(); // Your IEfsAgent implementation
EfsDispatcher.register(orders, "Orders");
```

Building starts the dispatcher threads. Dispatchers run for the application's
lifetime and cannot currently be shut down through the API. For a fuller
introduction, see the [Learning efs](#learning-efs) section, beginning with
`org.efs.dispatcher`.

### Release Notes

See [NEWS.md](NEWS.md) for detailed release notes and the changelog.

### 0.8.1 Highlights and Compatibility

- Dispatcher registration status listeners support monitoring and
  cleanup when an agent's event queue overflows. The dispatcher also
  retries scheduling ready agents that could not be placed on a run queue.
- Networking adds `ListCodec`, configurable list and array size limits,
  checked input-buffer bounds, and broader `ClassCodec` support.
- Update imports for `EfsCollectionInfo` and `EfsStringInfo`, now in
  `org.efs.event.annotation`, and for `EncodeException` and `DecodeException`,
  now in `org.efs.net.exception`. `EfsFile.Builder.fileExhaust` now accepts an
  `EfsDispatchTarget`; use `ConflationEvent.totalMissedEventCount()` instead
  of the removed per-poll missed-count accessors.
- `ClassCodec`'s encoded representation changed in 0.8.1. Keep the encoder
  and decoder versions aligned when exchanging values encoded by `ClassCodec`.

### API Documentation

Complete API documentation is available at: https://cwrapp.github.io/efs

## Learning efs

efs package javadocs explain how to use the package together with example code. You are encouraged to explore the javadoc packages in the following order:

### 1. `org.efs.dispatcher`
`EfsDispatcher` is the heart of efs. It turns the standard
thread-centric concurrent programming model on its head. With
dispatcher, agents are the primary focus with threads acting as
"software cores". Dispatcher threads simply provide cycles to
agents for processing the agent event queue.

`org.efs.dispatcher` package documentation
Explains the dispatcher architecture, how to use it, and compares
the efs dispatcher with java.util.concurrent, LMAX Disruptor and
SEDA (Staged Event-Driven Architecture).

**Key Topics:**
- Virtual single-threading guarantee
- Event delivery mechanisms
- Agent registration status monitoring
- Recovery when agents cannot be scheduled
- Performance characteristics
- Supports strict thread creation discipline.

### 2. `org.efs.dispatcher.config`
Explains how to configure dispatchers using [Typesafe Config](https://github.com/lightbend/config/) configuration bean classes stored in JSON file format.

**Key Topics:**
- JSON configuration structure
- Dispatcher tuning parameters
- Configuration best practices

### 3. `org.efs.bus`
Provides the event bus layer for type+topic-based, loosely
coupled communication between agents. `EfsEventBus` allows
producers to publish specific event types to named topics without
direct knowledge of downstream consumers, while subscribers
register interest in specific topics and receive matching events
through the dispatcher runtime.

**Key Topics:**
- Type+topic-based publish/subscribe routing
- Loose producer-consumer decoupling
- Dispatcher-backed event delivery

### 4. `org.efs.timer`
Contains `EfsScheduledExecutor`, which _roughly_ follows the
`java.util.concurrent.ScheduledExecutorService` interface but does not implement it.
Instead of using `ScheduledFuture`, it uses `EfsDispatcher` for timer delivery,
providing consistent event-processing semantics.

An efs scheduled executor may be created either programmatically or through a
Typesafe configuration file.

**Key Topics:**
- Timer scheduling
- Event-driven timer delivery
- Configuration options

### 5. `org.efs.activator`
This service steps an efs agent through stopped, standby, and active states in a thread-safe manner using efs dispatcher's virtual single-thread environment. User-defined `org.efs.activator.Workflow` implementations provide the order in which efs agents are stepped through their states.

**Key Topics:**
- Agent lifecycle management
- Workflow definitions
- State transitions

### 6. `org.efs.activator.config`
Explains how to define one or more activation workflows using a Typesafe configuration file.

**Key Topics:**
- Workflow configuration
- Agent ordering
- State machine definitions

### 7. `org.efs.logging`
Implements `org.slf4j.Logger` and `org.slf4j.LoggerFactory` with
`org.efs.logging.AsyncLogger` and `org.efs.logging.AsyncLoggerFactory`.
This logging uses the efs dispatcher to perform the actual logging work on a
dispatcher thread rather than inline with application code.

**Key Topics:**
- Async logging performance
- Integration with SLF4J
- Non-blocking log operations

### 8. `org.efs.io`
Provides `org.efs.io.EfsFile`, which supports access to past and future events
using [CQEngine](https://github.com/npgall/cqengine?tab=readme-ov-file) for
querying over a specified `EfsInterval`. `EfsFile` associates a publish
timestamp and a monotonic, continuous index with each event posted to the event
file.

Agents access an `EfsFile` through `org.efs.io.EfsFileConnection` using an
`EfsFile.AccessMode`. The framework automatically defines
`com.googlecode.cqengine.attribute.Attribute` instances based on the
`org.efs.io.CQAttribute` annotation. Only fields annotated with `@CQAttribute`
have a CQEngine attribute generated for them.

**Key Topics:**
- Stores events for a given event class and topic.
- Uses CQEngine `Query` class to retrieve events over a given interval (based on event row index or publish timestamp) and matching user query.
- User queries _must_ use CQEngine attributes provided by `EfsFile.attribute(String)`. Failure to do so causes the query to be ineffective.
- Events are held in memory; durable persistence is planned for a future release. Consider `EfsFile` a work-in-progress.
- Retrieval completion status when dispatching rows fails.

### 9. `org.efs.net`
Provides encoding and decoding of efs events in Aeron buffers.
`EfsEncoder` writes an event header containing its identifier and
version, followed by the encoded event body. `EfsFragmentHandler`
reads the header, selects the registered decoder, and forwards
decoded events to their configured dispatch targets.

Event classes declare stable, positive identifiers and versions
with `org.efs.event.annotation.EfsEventInfo`. Applications
implement `IEncoder` and `IDecoder` (or a combined `ICodec`) to
define the event's wire format. `EfsOutputBuffer` and
`EfsInputBuffer` provide sequential access to Aeron buffers, and
the codec packages include support for common Java, numeric, and
date/time types.

An event codec generator is planned for a future release.

**Key Topics:**
- Event identifiers, versions, and wire-format compatibility
- Implementing and registering event encoders and decoders
- Serializing event fields in a consistent order
- Encoding lists and configuring list and array size limits
- Class loading and primitive or array types in `ClassCodec`
- Checked decode bounds failures
- Integrating the fragment handler with Aeron subscriptions
- Dispatching decoded events to registered efs agents
- Handling unsupported event types and decode or dispatch failures

### efs Background

efs is a direct descendant of the 25-year-old [eBus](https://sourceforge.net/projects/ebus/) project. The goal is to preserve the best aspects of that work while forming a cleaner API that takes advantage of Java 21 features. This work is _not_ a re-implementation of eBus, but a step beyond it.

efs is based on the observation that applications require:

- **Historic events**: Access to past events for replay and analysis
- **Live events**: Real-time event delivery to active subscribers
- **Combined events**: Seamless handling of both historic and live event streams

eBus started with live event distribution only. A later attempt to add historic events to eBus, designed to fit into the eBus framework, was less than satisfactory. Hence, the need for a new framework supporting both historic and live event distribution from the start.

Designing a new efs event-persistence and distribution API is still ongoing. Release 0.6.2 introduced the event-delivery and processing API known as Dispatcher. It is similar to Disruptor and SEDA (Staged Event-Driven Architecture), but simpler and more focused. Dispatcher is designed to be a stand-alone API and useful on its own.

## Glossary

- **Virtual Single-Threading**: A guarantee that an agent is accessed by only one thread at any given moment, even if it may run on different threads over its lifespan. Eliminates the need for locks.

- **Dispatcher**: The core event delivery engine that ensures virtual single-threaded access and low-latency event processing.

- **Activator**: A service that manages agent lifecycle transitions (stopped → standby → active) in a thread-safe manner.

- **Agent**: A component that receives and processes events delivered by the dispatcher.

- **Event Persistence**: The ability to store events for later retrieval and replay, supporting both historic and live event streams.

- **Async Logging**: Logging that occurs asynchronously on a dispatcher thread, avoiding blocking of application code.

---

For more information, visit the [efs repository](https://github.com/cwrapp/efs) or the [API documentation](https://cwrapp.github.io/efs).
