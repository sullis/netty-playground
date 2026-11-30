# netty-playground

Netty experiments + test suite

# io_uring

Netty provides an io_uring transport for Linux
(`netty-transport-native-io_uring`). It is an alternative to the NIO and epoll transports.

- Linux only: requires a Linux kernel with io_uring support
- Native library classifiers: `linux-x86_64` and `linux-aarch_64`
- Availability check: `IoUring.isAvailable()` and `IoUring.unavailabilityCause()`
- Video: [io_uring](https://www.youtube.com/watch?v=y4cb39pBp0I)
- Tests in this project: [IoUringTest](src/test/java/io/github/sullis/netty/playground/IoUringTest.java)
  and [NettyTransportTest](src/test/java/io/github/sullis/netty/playground/NettyTransportTest.java)

# Netty tech talks

- 2025: [Netty](https://speakerdeck.com/sullis/netty-confoo-montreal-2025-02-27) - Sean Sullivan @ ConFoo Montreal
- 2025: [Netty](https://speakerdeck.com/sullis/netty-portland-java-user-group-2025-02-18) - Sean Sullivan @ Portland Java User Group
- 2024: [Netty](https://speakerdeck.com/sullis/netty-montreal-java-user-group-2024-05-21) - Sean Sullivan @ Montreal Java User Group
- 2024: [Netty](https://speakerdeck.com/sullis/netty-chicago-java-user-group-2024-04-17) - Sean Sullivan @ Chicago Java Users Group
- 2024: [Netty and Websockets - Devoxx Poland](https://www.youtube.com/watch?v=B1kTDSx78TA) - Arkadiusz Migala
- 2024: [Netty - Devoxx France](https://www.youtube.com/watch?v=CLsDEh61r1o) - Stéphane Landelle
- 2023: [Netty - Devoxx Belgium](https://www.youtube.com/watch?v=NvnOg6g4114) - Stéphane Landelle
- 2019: [Netty 5 Lessons Learned - Scale by the Bay](https://www.youtube.com/watch?v=hvYqSz_BgUM) - Norman Maurer
- 2018: [Netty internals](https://speakerdeck.com/normanmaurer/netty-internals-optimizations-everywhere) - Norman Maurer
- 2018: [Boosting Apache Cassandra's performance using Netty](https://www.youtube.com/watch?v=ZXytCqujbwE) - Dinesh Joshi
- 2018: [Enabling Microservices @ Apple](https://www.youtube.com/watch?v=Ms8vriZ6ieU) - Scott Mitchell @ Devoxx
- 2017: [Zuul's Journey to non-blocking](https://www.youtube.com/watch?v=2oXqbLhMS_A) - Arthur Gonigberg
- 2016: [Netty - Devoxx Belgium](https://www.youtube.com/watch?v=DKJ0w30M0vg) - Norman Maurer
- 2015: Netty at Apple [slides](https://speakerdeck.com/normanmaurer/connectivity) and [video](http://www.infoq.com/presentations/apple-netty) - Norman Maurer @ QCon SF 2015
- 2014: [Why Netty?](http://normanmaurer.me/presentations/2014-netflix-netty/slides.html) - Norman Maurer

# Articles

## Tutorials and Guides
- [Introduction to Netty - Baeldung](https://www.baeldung.com/netty)
- [Java Netty: A Comprehensive Guide - Java Spring](https://www.javaspring.net/blog/java-netty/)
- [Building Real-Time Communication Systems with Netty: A Step-by-Step Guide](https://the-pi-guy.com/blog/building_realtime_communication_systems_with_netty_a_stepbystep_guide/)
- [Netty Tutorial - SO Documentation](https://so.parthpatel.net/netty/)

## Company Engineering Blogs
- [Netty @ LinkedIn](https://www.linkedin.com/blog/engineering/infrastructure/solving-espresso-s-scalability-and-performance-challenges-to-sup)
- [Flink SSL performance: netty-tcnative-boringssl](https://www.ververica.com/blog/how-openssl-in-ververica-platform-improves-your-flink-job-performance)

## Performance and Best Practices
- [Building a Performant Application Using Netty - DZone](https://dzone.com/articles/building-a-performant-application-using-netty)
- [Learn Java and Netty Performance Tuning with the HTTP/2 Protocol - Alibaba Cloud](https://www.alibabacloud.com/blog/learn-java-%26-netty-performance-tuning-with-the-http2-protocol-case-tools-tips-and-methodology_600312)
- [Netty 4 Optimisation - Sheldon Ip](https://sheldonip.github.io/posts/netty-4-optimisation/)
- [Maximizing Performance with Netty and Reactive Programming in Java](https://objectcomputing.com/how-we-share/articles/2024/06/27/maximizing-performance-netty-and-reactive-programming-java)

  
