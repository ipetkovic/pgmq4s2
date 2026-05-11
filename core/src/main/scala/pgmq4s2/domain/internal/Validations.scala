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

package pgmq4s2.domain.internal

private[pgmq4s2] object Validations {

  private val queueNameForbidden = """[\$;']|--""".r
  private val queueNameUppercase = """[A-Z]""".r

  def queueName(name: String): Either[String, Unit] =
    if (name.isEmpty) Left("QueueName must not be empty")
    else if (name.length > 48) Left(s"QueueName must be at most 48 characters, got ${name.length}")
    else if (queueNameUppercase.findFirstIn(name).isDefined)
      Left("QueueName must be lowercase (PGMQ lowercases names server-side)")
    else
      queueNameForbidden.findFirstIn(name) match {
        case Some(m) => Left(s"QueueName contains forbidden character or sequence: '$m'")
        case None    => Right(())
      }

  private val routingKeyAllowed = """^[a-zA-Z0-9._-]+$""".r

  def routingKey(key: String): Either[String, Unit] =
    if (key.isEmpty) Left("RoutingKey must not be empty")
    else if (key.length > 255) Left(s"RoutingKey must be at most 255 characters, got ${key.length}")
    else if (routingKeyAllowed.findFirstIn(key).isEmpty)
      Left("RoutingKey contains invalid characters (allowed: a-zA-Z0-9._-)")
    else if (key.startsWith(".")) Left("RoutingKey must not start with a dot")
    else if (key.endsWith(".")) Left("RoutingKey must not end with a dot")
    else if (key.contains("..")) Left("RoutingKey must not contain consecutive dots")
    else Right(())

  private val topicPatternAllowed = """^[a-zA-Z0-9._\-*#]+$""".r

  def topicPattern(pattern: String): Either[String, Unit] =
    if (pattern.isEmpty) Left("TopicPattern must not be empty")
    else if (pattern.length > 255) Left(s"TopicPattern must be at most 255 characters, got ${pattern.length}")
    else if (topicPatternAllowed.findFirstIn(pattern).isEmpty)
      Left("TopicPattern contains invalid characters (allowed: a-zA-Z0-9._-*#)")
    else if (pattern.startsWith(".")) Left("TopicPattern must not start with a dot")
    else if (pattern.endsWith(".")) Left("TopicPattern must not end with a dot")
    else if (pattern.contains("..")) Left("TopicPattern must not contain consecutive dots")
    else if (pattern.contains("**"))
      Left("TopicPattern must not contain consecutive stars (**), use # for multi-segment matching")
    else if (pattern.contains("##"))
      Left("TopicPattern must not contain consecutive hashes (##), a single # already matches zero or more segments")
    else if (pattern.contains("*#") || pattern.contains("#*"))
      Left("TopicPattern must not contain adjacent wildcards (*# or #*), separate wildcards with dots")
    else Right(())
}
