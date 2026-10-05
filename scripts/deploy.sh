#!/bin/bash

# if [ "$#" -eq 0 ]; then
#     echo "$@"
# done

(
    docker compose up -d --build $@
)