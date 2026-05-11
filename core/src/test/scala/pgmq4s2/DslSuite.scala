/*
 * Copyright (c) 2026 Matej Cerny
 * Copyright (c) 2026 Ivo Petkovic
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to
 * use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of
 * the Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
 * IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
 * CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package pgmq4s2

import pgmq4s2.domain._
import pgmq4s2.domain.pagination._
import pgmq4s2.testing.TypeChecks.typeChecks
import weaver.SimpleIOSuite

/** Compile-time positive + negative tests for the Scala 2.13 macros.
  *
  * Positive tests use the macro at the call site and confirm a non-null result. Negative tests use the [[typeChecks]]
  * helper to confirm the macro rejects bad inputs at compile time (i.e. the literal string fails to typecheck).
  */
object DslSuite extends SimpleIOSuite {

  // === q"..." interpolator ===

  pureTest("q\"...\" accepts a valid queue name literal") {
    val name: QueueName = q"valid-queue"
    expect(name.value == "valid-queue")
  }

  pureTest("q\"...\" rejects an uppercase queue name at compile time") {
    expect.all(
      !typeChecks("""{import pgmq4s2.domain._; q"InvalidName"}"""),
      typeChecks("""{import pgmq4s2.domain._; q"good-name"}""")
    )
  }

  pureTest("q\"...\" rejects an empty queue name at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; q""}"""))
  }

  pureTest("q\"...\" rejects forbidden character at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; q"bad;name"}"""))
  }

  // === rk"..." interpolator ===

  pureTest("rk\"...\" accepts a valid routing key literal") {
    val key: RoutingKey = rk"orders.eu.created"
    expect(key.value == "orders.eu.created")
  }

  pureTest("rk\"...\" rejects a routing key with spaces at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; rk"has space"}"""))
  }

  pureTest("rk\"...\" rejects a leading dot at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; rk".starts.with.dot"}"""))
  }

  // === tp"..." interpolator ===

  pureTest("tp\"...\" accepts a valid topic pattern literal") {
    val pattern: TopicPattern = tp"orders.*"
    expect(pattern.value == "orders.*")
  }

  pureTest("tp\"...\" rejects consecutive stars at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; tp"foo.**.bar"}"""))
  }

  pureTest("tp\"...\" rejects adjacent wildcards at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; tp"foo.*#"}"""))
  }

  // === .secondsDelay / .minutesDelay ===

  pureTest(".secondsDelay accepts non-negative literals") {
    val d: Delay = 30.secondsDelay
    expect(d.toSeconds == 30)
  }

  pureTest(".secondsDelay rejects negative literals at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; (-1).secondsDelay}"""))
  }

  pureTest(".minutesDelay accepts non-negative literals") {
    val d: Delay = 2.minutesDelay
    expect(d.toSeconds == 120)
  }

  // === .secondsVisibility / .minutesVisibility ===

  pureTest(".secondsVisibility accepts non-negative literals") {
    val vt: VisibilityTimeout = 30.secondsVisibility
    expect(vt.toSeconds == 30)
  }

  pureTest(".secondsVisibility rejects negative literals at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain._; (-1).secondsVisibility}"""))
  }

  // === .messages ===

  pureTest(".messages accepts positive literals") {
    val bs: BatchSize = 10.messages
    expect(bs.value == 10)
  }

  pureTest(".messages rejects zero and negative literals at compile time") {
    expect.all(
      !typeChecks("""{import pgmq4s2.domain._; 0.messages}"""),
      !typeChecks("""{import pgmq4s2.domain._; (-5).messages}""")
    )
  }

  // === .pageSize ===

  pureTest(".pageSize accepts positive literals") {
    val ps: PageSize = 25.pageSize
    expect(ps.value == 25)
  }

  pureTest(".pageSize rejects zero literal at compile time") {
    expect(!typeChecks("""{import pgmq4s2.domain.pagination._; 0.pageSize}"""))
  }
}
